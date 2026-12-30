package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.services.coop.CoopConnectionInvite;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CoopNativeScene;
import com.watabou.noosa.Game;

/** Native protocol login. Credentials remain in memory only. */
public final class WndCoopNativeConnect {
    private String host, pin;
    private int port, slot;
    public void open() {
        Game.scene().addToFront(new WndOptions("原版地牢联机","使用部署方私下发送给本人的邀请码，或手动输入连接信息。","读取剪贴板邀请码","手动连接","取消"){
            @Override protected void onSelect(int index){
                if(index==0)inviteFromClipboard();
                else if(index==1)manual();
            }
        });
    }
    private void inviteFromClipboard(){
        final CoopConnectionInvite invite;
        try{
            invite=CoopConnectionInvite.parse(Gdx.app.getClipboard().getContents());
        }catch(RuntimeException e){
            error("邀请码无效或版本不匹配。请复制自己的完整邀请码，或使用手动连接。");return;
        }
        Game.scene().addToFront(new WndOptions("确认联机","地址："+invite.endpoint()+"\n玩家 "+(invite.slot()+1)
                +"\nTLS 指纹："+invite.fingerprint()+"\n仅连接你本人信任的部署方。不要公开分享邀请码。",
                "确认连接","取消"){
            @Override protected void onSelect(int index){
                if(index==0)invite.connect(CoopNativeScene::connect);
            }
        });
    }
    private void manual() {
        ask("联机地址", "本地测试用 127.0.0.1:27182。远程连接必须使用 TLS。", "127.0.0.1:27182", 160, value -> {
            int split=value.lastIndexOf(':');
            try {
                if(split<=0)throw new IllegalArgumentException();
                host=value.substring(0,split).trim();
                if(host.startsWith("[")&&host.endsWith("]"))host=host.substring(1,host.length()-1);
                port=Integer.parseInt(value.substring(split+1).trim());
                if(host.isEmpty()||port<1||port>65535)throw new IllegalArgumentException();
            }catch(RuntimeException e){error("请输入有效的主机:端口");return;}
            chooseSlot();
        });
    }
    private void chooseSlot(){
        Game.scene().addToFront(new WndOptions("选择席位", "两个客户端必须使用各自不同的席位和令牌。", "玩家 1", "玩家 2"){
            @Override protected void onSelect(int index){
                slot=index;
                boolean loopback=host.equals("127.0.0.1")||host.equals("::1");
                ask("TLS 证书指纹",loopback?"本机明文测试可留空；本机 TLS 测试请填写证书指纹。":"请填写部署方提供的 SHA-256 证书指纹。","",95,value->{
                    pin=value.replace(":","").replace(" ","").toLowerCase(java.util.Locale.ROOT);
                    if(!(loopback&&pin.isEmpty())&&!pin.matches("[0-9a-f]{64}")){error("证书指纹格式错误");return;}
                    credential();
                });
            }
        });
    }
    private void credential(){
        ask("席位令牌","输入服务端生成的 64 位十六进制令牌。不要使用服务器密码。","",64,value->{
            if(!value.matches("[0-9a-f]{64}")){error("令牌格式错误");return;}
            CoopNativeScene.connect(host,port,pin,slot,value);
        });
    }
    private interface Accept { void accept(String value); }
    private void ask(String title,String body,String initial,int max,Accept accept){
        Game.scene().addToFront(new WndTextInput(title,body,initial,max,false,"继续","取消"){
            @Override public void onSelect(boolean positive,String text){if(positive)accept.accept(text.trim());}
        });
    }
    private void error(String message){
        Game.scene().addToFront(new WndMessage(message));
    }
}
