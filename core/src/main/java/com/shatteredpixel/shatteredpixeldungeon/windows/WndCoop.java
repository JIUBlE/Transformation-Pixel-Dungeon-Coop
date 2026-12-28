/*
 * Transformation Pixel Dungeon cooperative prototype.
 * Licensed under GPL-3.0, as part of the original project.
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.CoopCombatStats.Totals;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopWireClient;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;

import java.util.ArrayList;

/** An isolated playable multiplayer test arena. Never reads or writes Dungeon.hero or single-player saves. */
public final class WndCoop extends Window {
    private static final int WIDTH = 120;
    private static String endpoint = "127.0.0.1:27182";
    private static String certificatePin = "";
    private static String playerName = "探险者";
    private static String lastToken, lastCode, lastEndpoint, lastPin;
    private final ArrayList<Gizmo> widgets = new ArrayList<>();
    private CoopWireClient client;
    private JsonValue state;
    private int slot = -1;
    private long sentRevision = -1;
    private int queuedX=-1, queuedY=-1, queuedFromX, queuedFromY;
    private String status = "本地联机试炼：双人独立行动。";
    private boolean connecting;
    private boolean destroyed;
    private RenderedTextBlock latencyLabel;
    private long shownLatency = Long.MIN_VALUE;

    public WndCoop() {
        super();
        rebuild();
    }

    private void clearWidgets() {
        for (Gizmo widget : widgets) {
            erase(widget);
            widget.destroy();
        }
        widgets.clear();
        latencyLabel = null;
        shownLatency = Long.MIN_VALUE;
    }

    private void widget(Gizmo widget) {
        widgets.add(widget);
        add(widget);
    }

    private float label(String s, float y, int size, int color) {
        RenderedTextBlock text = PixelScene.renderTextBlock(s, size);
        text.maxWidth(WIDTH);
        text.hardlight(color);
        text.setPos(0, y);
        widget(text);
        return text.bottom() + 2;
    }

    private RedButton button(String s, float x, float y, float w, float h, int size, Runnable action) {
        RedButton b = new RedButton(s, size) {
            @Override protected void onClick() {
                action.run();
            }
        };
        b.setRect(x, y, w, h);
        widget(b);
        return b;
    }

    private void input(String title, String help, String initial, int max, java.util.function.Consumer<String> action) {
        ShatteredPixelDungeon.scene().addToFront(new WndTextInput(title, help, initial, max, false, "确定", "取消") {
            @Override public void onSelect(boolean positive, String text) {
                if (positive && !destroyed) action.accept(text.trim());
            }
        });
    }

    private static String quote(String value) {
        return CoopWireClient.quote(value);
    }

    private static String[] address(String value) {
        int colon = value.lastIndexOf(':');
        if (colon <= 0 || colon == value.length() - 1) throw new IllegalArgumentException();
        String host = value.substring(0, colon);
        if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
        int port = Integer.parseInt(value.substring(colon + 1));
        if (port < 1 || port > 65535 || host.isEmpty() || host.contains(" ")) throw new IllegalArgumentException();
        return new String[]{host, Integer.toString(port)};
    }

    private void connect(String request, String target) {
        if (connecting) return;
        try {
            String[] address = address(target);
            if (client != null) client.close();
            client = new CoopWireClient(address[0], Integer.parseInt(address[1]), certificatePin);
            if (!client.send(request)) throw new IllegalStateException();
            state = null;
            slot = -1;
            sentRevision = -1;
            queuedX=queuedY=-1;
            connecting = true;
            status = "正在连接服务器……";
        } catch (RuntimeException e) {
            if (client != null) client.close();
            client = null;
            connecting = false;
            status = "地址无效或无法连接。";
        }
        rebuild();
    }

    private void send(String request) {
        if (client == null || !client.send(request)) {
            status = "连接不可用，请重新连接。";
            rebuild();
        }
    }

    private void disconnect() {
        if (client != null) {
            client.close();
            client = null;
        }
        connecting = false;
        state = null;
        slot = -1;
        sentRevision = -1;
        queuedX=queuedY=-1;
        status = "已离开连接，可恢复最近的房间。";
        rebuild();
    }

    @Override public void update() {
        super.update();
        if (client == null) return;
        boolean changed = false;
        for (int i = 0; i < 32; i++) {
            String line = client.poll();
            if (line == null) break;
            try {
                JsonValue value = new JsonReader().parse(line);
                String type = value.getString("type");
                if ("welcome".equals(type)) {
                    slot = value.getInt("slot");
                    lastToken = value.getString("token");
                    lastCode = value.getString("code");
                    // Reconnect always uses the endpoint from the successful connection.
                    lastEndpoint = endpoint;
                    lastPin = certificatePin;
                    connecting = false;
                    status = "已加入房间";
                    changed = true;
                } else if ("state".equals(type)) {
                    if (value.getInt("protocol") != CoopWireClient.PROTOCOL)
                        throw new IllegalArgumentException("protocol mismatch");
                    state = value;
                    sentRevision = -1;
                    connecting = false;
                    status = "";
                    flushQueuedMove();
                    changed = true;
                } else if ("error".equals(type)) {
                    connecting = false;
                    sentRevision = -1;
                    status = explain(value.getString("code"));
                    changed = true;
                } else if ("transport_error".equals(type)) {
                    status = "连接断开，可恢复最近的房间。";
                    client.close();
                    client = null;
                    connecting = false;
                    state = null;
                    slot = -1;
                    sentRevision = -1;
                    queuedX=queuedY=-1;
                    changed = true;
                    break;
                }
            } catch (RuntimeException e) {
                status = "联机协议数据不兼容。";
                client.close();
                client = null;
                state = null;
                slot = -1;
                connecting = false;
                changed = true;
                break;
            }
        }
        if (changed) rebuild();
        updateLatency();
    }

    private static String explain(String code) {
        switch (code) {
            case "ROOM_NOT_FOUND": return "找不到房间。";
            case "ROOM_FULL": return "房间已满或游戏已开始。";
            case "STALE_STATE": return "状态已更新，请重试。";
            case "NOT_YOUR_TURN": return "还不是你的回合。";
            case "INVALID_MOVE": return "只能移动到相邻空格。";
            case "INVALID_PATH": return "没有可通行的路径。";
            case "NOT_EXPLORING": return "已进入交战，请重新选择行动。";
            case "EXPLORATION_PLAN_REQUIRED": return "已进入探索模式，请点选目的地。";
            case "OUT_OF_RANGE": return "目标不在攻击范围内。";
            case "CANNOT_HEAL": return "没有药水或血量已满。";
            case "CANNOT_REVIVE": return "需要相邻、倒下的队友及药水。";
            case "PEER_OFFLINE": return "队友断线，等待重连。";
            case "INVALID_NAME": return "昵称不合法。";
            case "SERVER_FULL": return "服务器房间已满。";
            case "BAD_TOKEN": return "房间恢复凭证失效。";
            default: return "操作失败：" + code;
        }
    }

    private void updateLatency() {
        if (latencyLabel == null) return;
        long ms = client == null ? -1 : client.rttMillis();
        if (ms == shownLatency) return;
        shownLatency = ms;
        latencyLabel.text(ms < 0 ? "-- ms" : ms + " ms");
        latencyLabel.hardlight(ms < 0 ? 0xAAAAAA : ms < 100 ? 0x80D080 : ms < 250 ? 0xEAC36C : 0xF08080);
        latencyLabel.setPos(WIDTH - latencyLabel.width(), 1);
    }

    private void rebuild() {
        clearWidgets();
        float y = label("双人联机 · 试炼版", 0, 8, TITLE_COLOR);
        latencyLabel = PixelScene.renderTextBlock("-- ms", 6);
        widget(latencyLabel);
        updateLatency();
        if (state == null || slot < 0) {
            y = label("试炼地图不影响原版单机存档。", y, 6, WHITE);
            y = label("服务器：" + endpoint, y, 6, WHITE);
            y = label("昵称：" + playerName, y, 6, WHITE);
            y = label(status, y, 6, WHITE);
            button("服务器地址", 0, y, 59, 16, 7, () ->
                    input("服务器地址", "输入主机:端口；本机默认为127.0.0.1:27182。", endpoint, 100, value -> {
                        try { address(value); if(!value.equals(endpoint)) certificatePin=""; endpoint = value; status = "服务器地址已设置。"; }
                        catch (RuntimeException e) { status = "地址格式无效。"; }
                        rebuild();
                    })).enable(!connecting);
            button("修改昵称", 61, y, 59, 16, 7, () ->
                    input("昵称", "两名玩家可使用不同昵称。", playerName, 20, value -> {
                        if (!value.isEmpty()) playerName = value;
                        rebuild();
                    })).enable(!connecting);
            y += 18;
            button(certificatePin.isEmpty()?"自建服务器证书指纹":"证书指纹已设置",0,y,120,15,7,()->
                    input("证书指纹","从可信的服务器管理员处获取 SHA-256 指纹。使用受信 CA 证书时可留空。",certificatePin,96,value->{
                        String clean=value.replace(":","").replace(" ","").toLowerCase(java.util.Locale.ROOT);
                        if(clean.isEmpty()||clean.matches("[0-9a-f]{64}")) {
                            certificatePin=clean;status="证书配置已设置。";
                        } else status="指纹必须为64位十六进制字符。";
                        rebuild();
                    })).enable(!connecting);
            y += 17;
            button("创建房间", 0, y, 59, 18, 7, () ->
                    connect("{\"type\":\"create\",\"protocol\":1,\"name\":" + quote(playerName) + "}", endpoint)).enable(!connecting);
            button("加入房间", 61, y, 59, 18, 7, () ->
                    input("房间号", "输入队友发来的八位房间号。", "", 8, code ->
                            connect("{\"type\":\"join\",\"protocol\":1,\"name\":" + quote(playerName)
                                    + ",\"code\":" + quote(code) + "}", endpoint))).enable(!connecting);
            y += 20;
            button("恢复最近房间", 0, y, 120, 16, 7, () -> {
                endpoint = lastEndpoint;
                certificatePin = lastPin == null ? "" : lastPin;
                connect("{\"type\":\"resume\",\"protocol\":1,\"code\":" + quote(lastCode)
                        + ",\"token\":" + quote(lastToken) + "}", endpoint);
            }).enable(!connecting && lastToken != null && lastEndpoint != null);
            y += 18;
            button("关闭", 0, y, 120, 16, 7, this::hide);
            resize(WIDTH, (int)(y+17));
            return;
        }
        String phase = state.getString("phase");
        if ("lobby".equals(phase)) {
            String code = state.getString("code");
            y = label("房间号：" + code, y, 8, TITLE_COLOR);
            y = label("房间满员后双方准备即可开局。", y, 6, WHITE);
            JsonValue players = state.get("players");
            for (int i=0; i<2; i++) {
                JsonValue p = players.get(i);
                y = label(p.isNull() ? "玩家" + (i+1) + "：等待加入" :
                        (i==slot ? "我：" : "队友：") + p.getString("name") + "  " +
                                className(p.getString("hero")) +
                                (!p.getBoolean("connected") ? "（断线）" : p.getBoolean("ready") ? "（已准备）" : "（未准备）"),
                        y, 7, i==slot ? 0x66DD88 : 0x88CCFF);
            }
            if (!status.isEmpty()) y = label(status,y,6,0xFFCC66);
            button("战士", 0,y,59,17,7, () -> send("{\"type\":\"class\",\"hero\":\"fighter\"}"));
            button("法师", 61,y,59,17,7, () -> send("{\"type\":\"class\",\"hero\":\"mage\"}"));
            y += 19;
            boolean ready = players.get(slot).getBoolean("ready");
            button(ready?"取消准备":"准备",0,y,59,17,7,
                    ()->send("{\"type\":\"ready\",\"ready\":"+(!ready)+"}"));
            button("复制房间号",61,y,59,17,7,()->Gdx.app.getClipboard().setContents(code));
            y += 19;
            button("断开 / 返回",0,y,120,16,7,this::disconnect);
            resize(WIDTH,(int)(y+17));
            return;
        }
        JsonValue players = state.get("players");
        JsonValue self=players.get(slot), ally=players.get(1-slot);
        y = label("我 "+self.getInt("hp")+"/"+self.getInt("max_hp")+" 药 "+self.getInt("potions")
                +" | 友 "+ally.getInt("hp")+"/"+ally.getInt("max_hp")+" 药 "+ally.getInt("potions"),y,6,WHITE);
        if (self.getInt("bleedout")>0 || ally.getInt("bleedout")>0)
            y = label("倒地救援："+(self.getInt("bleedout")>0 ? "我剩 "+self.getInt("bleedout")+" 轮" :
                    "队友剩 "+ally.getInt("bleedout")+" 轮，点击相邻队友救起"),y,6,0xFF8888);
        boolean playing = "playing".equals(phase);
        boolean explore = "explore".equals(state.getString("mode"));
        boolean myTurn = playing && !explore && !state.getBoolean("paused") && state.getInt("turn")==slot;
        long revision = state.getLong("revision");
        String turnText = "won".equals(phase)?"试炼通关！":"lost".equals(phase)?"双人战败":
                state.getBoolean("paused")?"队友离线，等待重连":explore?"探索：点选目标/跟随":
                myTurn?"交战：你的回合":"交战：队友回合";
        y = label(turnText+" · 轮 "+state.getInt("round"),y,7,explore||myTurn?0x66DD88:0xFFFFAA);
        boolean selfStandby=self.getBoolean("auto_wait");
        boolean allyStandby=ally.getBoolean("auto_wait");
        JsonValue plans=state.get("plans");
        if(playing && (selfStandby||allyStandby||explore))
            y=label((selfStandby?"我已待命":"我："+(explore&&!plans.get(slot).isNull()?"已规划":"操作"))
                   +" | "+(allyStandby?"队友待命":"友："+(explore&&!plans.get(1-slot).isNull()?"已规划":"操作")),y,6,0xAACCEE);
        JsonValue map = state.get("map");
        if (map.size != 7) { resize(WIDTH,(int)y); return; }
        float gridY = y;
        for(int row=0;row<7;row++) {
            String line = map.getString(row);
            if(line.length()!=9) continue;
            for(int col=0;col<9;col++) {
                final int x=col, gy=row;
                String glyph=line.charAt(col)=='#'?"墙":"·";
                int tint=line.charAt(col)=='#'?0x777777:0xDDDDDD;
                if(!self.getBoolean("dead") && self.getInt("x")==col && self.getInt("y")==row) { glyph=self.getInt("hp")>0?"我":"倒"; tint=0x66DD88; }
                else if(!ally.getBoolean("dead") && ally.getInt("x")==col && ally.getInt("y")==row) { glyph=ally.getInt("hp")>0?"友":"倒"; tint=0x88CCFF; }
                else {
                    for(JsonValue m:state.get("monsters")) if(m.getInt("x")==col && m.getInt("y")==row) {glyph="怪";tint=0xFF8877;}
                    for(JsonValue l:state.get("loot")) if(l.getInt("x")==col && l.getInt("y")==row) { if("·".equals(glyph)) {glyph="药";tint=0xFFFF88;} }
                }
                final boolean empty="·".equals(glyph)||"药".equals(glyph);
                final boolean far=Math.abs(self.getInt("x")-col)+Math.abs(self.getInt("y")-row)>1;
                if (queuedX==col && queuedY==row) tint=0xFFFF00;
                RedButton cell=button(glyph, (WIDTH-9*12)/2f+col*12, gridY+row*11, 12,11,6,()->{
                    if(explore && empty) plan(revision,"move",x,gy);
                    else if(myTurn) act(revision,"\"action\":\""+(empty&&far?"path":"cell")+"\",\"x\":"+x+",\"y\":"+gy);
                    else if(empty) {
                        queuedX=x;queuedY=gy;queuedFromX=self.getInt("x");queuedFromY=self.getInt("y");
                        if(selfStandby||self.getBoolean("wait_once"))send("{\"type\":\"standby\",\"enabled\":false}");
                        status="已预选移动，轮到你且目标仍安全时执行。";
                        rebuild();
                    }
                });
                cell.textColor(tint);
                cell.enable(playing && !state.getBoolean("paused") && self.getInt("hp")>0 &&
                        (explore&&empty || myTurn&&sentRevision!=revision || !myTurn&&!explore&&empty) && line.charAt(col)!='#');
            }
        }
        y=gridY+7*11+2;
        JsonValue log=state.get("log");
        String message=!status.isEmpty()?status:(log.size==0?"":log.getString(log.size-1));
        y=label(message,y,6,0xFFDD99);
        boolean canAct=myTurn && sentRevision!=revision;
        boolean controls=playing && !state.getBoolean("paused") && self.getInt("hp")>0;
        RedButton clock=new RedButton(selfStandby?"停止":"时钟",6){
            @Override protected void onClick(){
                queuedX=queuedY=-1;
                if(selfStandby) send("{\"type\":\"standby\",\"enabled\":false}");
                else send("{\"type\":\"wait_once\"}");
            }
            @Override protected boolean onLongClick(){
                queuedX=queuedY=-1;
                send("{\"type\":\"standby\",\"enabled\":" + (!selfStandby) + "}");
                return true;
            }
        };
        clock.setRect(0,y,29,15);widget(clock);clock.enable(controls);
        boolean following=explore&&!plans.get(slot).isNull()&&"follow".equals(plans.getString(slot));
        button(explore?(following?"取消跟随":"跟随"):queuedX>=0?"取消预选":"让回合",30,y,29,15,6,()->{
            if(explore) plan(revision,following?"cancel":"follow",0,0);
            else if(queuedX>=0){queuedX=queuedY=-1;status="已取消预选。";rebuild();}
            else act(revision,"\"action\":\"yield\"");
        }).enable(controls && (explore||queuedX>=0||canAct));
        button("治疗",60,y,29,15,6,()->{
            if(explore)plan(revision,"heal",0,0);
            else act(revision,"\"action\":\"heal\"");
        }).enable(controls&&(explore||canAct));
        button("退出",90,y,30,15,6,this::disconnect);
        y+=17;
        button("战斗贡献",0,y,WIDTH,15,7,()->ShatteredPixelDungeon.scene().addToFront(
                new WndCoopCombatStats(this::combatReport)));
        resize(WIDTH,(int)(y+16));
    }

    private WndCoopCombatStats.Report combatReport(){
        if(state==null||slot<0||"lobby".equals(state.getString("phase")))return null;
        JsonValue players=state.get("players");
        Totals[] totals=new Totals[2];
        String[] names=new String[2];
        for(int i=0;i<2;i++){
            JsonValue p=players.get(i);
            // Older trial servers do not have trusted counters: don't fabricate zero.
            if(p==null||p.isNull()||!p.has("damage_dealt")||!p.has("damage_taken"))return null;
            names[i]=p.getString("name");
            totals[i]=new Totals(p.getLong("damage_dealt"),p.getLong("damage_taken"),0,0);
        }
        return new WndCoopCombatStats.Report(state.getString("code"),state.getLong("revision"),1,names,totals,totals);
    }

    /** A queued move is a local intent, not a committed future network action. */
    private void flushQueuedMove() {
        if(queuedX<0||slot<0||state==null||client==null) return;
        if(!"playing".equals(state.getString("phase"))||"explore".equals(state.getString("mode"))){queuedX=queuedY=-1;return;}
        if(state.getInt("turn")!=slot||state.getBoolean("paused")) return;
        JsonValue self=state.get("players").get(slot), ally=state.get("players").get(1-slot);
        boolean safe=self.getInt("hp")>0&&self.getInt("x")==queuedFromX&&self.getInt("y")==queuedFromY;
        if(!ally.getBoolean("dead")&&ally.getInt("x")==queuedX&&ally.getInt("y")==queuedY) safe=false;
        for(JsonValue monster:state.get("monsters"))
            if(monster.getInt("x")==queuedX&&monster.getInt("y")==queuedY) safe=false;
        int x=queuedX,y=queuedY;
        queuedX=queuedY=-1;
        if(!safe){status="局势已变化，预选行动已取消。";return;}
        long revision=state.getLong("revision");
        String action=Math.abs(x-queuedFromX)+Math.abs(y-queuedFromY)>1?"path":"cell";
        if(client.send("{\"type\":\"act\",\"revision\":"+revision+",\"action\":\""+action+"\",\"x\":"+x+",\"y\":"+y+"}"))
            sentRevision=revision;
        else status="无法提交预选行动。";
    }

    private void plan(long revision,String kind,int x,int y){
        queuedX=queuedY=-1;
        String fields="move".equals(kind)?",\"x\":"+x+",\"y\":"+y:"";
        send("{\"type\":\"plan\",\"revision\":"+revision+",\"kind\":"+quote(kind)+fields+"}");
    }

    private static String className(String id) {return "mage".equals(id)?"法师":"战士";}

    private void act(long revision, String fields) {
        if (sentRevision==revision || client==null) return;
        sentRevision=revision;
        send("{\"type\":\"act\",\"revision\":"+revision+","+fields+"}");
        rebuild();
    }

    @Override public void destroy() {
        destroyed=true;
        if(client!=null) { client.close(); client=null; }
        super.destroy();
    }
}
