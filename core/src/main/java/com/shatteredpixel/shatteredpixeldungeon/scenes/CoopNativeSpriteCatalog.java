package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;

/** Allow-list of existing sprite atlas first frames. Never load a path from the wire. */
final class CoopNativeSpriteCatalog {
    static boolean replicaSprite(String name){
        return "AlienatedPrismaticGuardSprite".equals(name)||"TwistedMirrorSprite".equals(name)
                ||"MyriadBlackShadowSprite".equals(name);
    }
    /**
     * Use the shipped hero atlas and original replica tints. The native Myriad
     * overlay follows the avatar's actual motion and camera at the same floor line.
     * No local hero, item or protected source slot is used.
     */
    static Image replica(String name,String observedClass,int tier){
        HeroClass cl=observedClass==null?HeroClass.WARRIOR:HeroClass.valueOf(observedClass);
        Image avatar=HeroSprite.avatar(cl,observedClass==null?0:tier,0);
        if("MyriadBlackShadowSprite".equals(name)){
            avatar.tint(0f,0f,0f,.94f);avatar.alpha(.94f);
        }else if("TwistedMirrorSprite".equals(name)){
            avatar.tint(.025f,.01f,.06f,.80f);avatar.alpha(.52f);
        }else{
            avatar.tint(.02f,.06f,.10f,.72f);avatar.alpha(1f);
        }
        Image result=new ReplicaImage(avatar,name);avatar.destroy();return result;
    }
    static final class ReplicaImage extends Image {
        private final Image overlay;
        private final Flare aura;
        private int overlayFrame;
        ReplicaImage(Image source,String name){
            super(source);
            boolean myriad="MyriadBlackShadowSprite".equals(name),mirror="TwistedMirrorSprite".equals(name);
            overlay=myriad?new Image(Assets.Sprites.MYRIAD_BLACK_SHADOW_OVERLAY,0,0,16,16):null;
            // Original CharSprite AURA uses a five-ray light flare, 90 deg/s.
            aura=new Flare(5,Math.max(Math.max(width,height)+4,16));
            aura.angularSpeed=90;aura.color(myriad?0x24102E:mirror?0x7A36B5:0x79CFFF,true);
        }
        void moving(boolean moving){
            if(overlay==null)return;
            int next=moving?1:0;
            if(next!=overlayFrame){
                overlayFrame=next;
                overlay.frame(16*next,0,16,16);
            }
        }
        @Override public void update(){
            super.update();aura.update();
        }
        /** Game draws before the next update. A frame commit can replace
         * the avatar, then a tween can move it before the following draw.
         * Keep attached visuals coherent in both stages, not just in draw(). */
        void syncAttachments(){
            aura.camera=camera();aura.point(center());aura.scale.set(scale);
            if(overlay==null)return;
            // Original authored overlay is 16x16; align the live avatar width
            // and height (some heroes differ) at center and floor line.
            overlay.camera=camera();overlay.scale.set(scale);
            overlay.x=x+(width-overlay.width)*scale.x*.5f;
            overlay.y=y+(height-overlay.height)*scale.y;
            overlay.am=am;overlay.aa=aa;
            if(overlay.flipHorizontal!=flipHorizontal){
                overlay.flipHorizontal=flipHorizontal;overlay.frame(overlay.frame());
            }
        }
        @Override public void draw(){
            syncAttachments();
            aura.draw();
            super.draw();
            if(overlay!=null)overlay.draw();
        }
        @Override public void destroy(){if(overlay!=null)overlay.destroy();aura.destroy();super.destroy();}
    }
    static Image ward(int tier){
        int[][] frames={{0,0,9,10},{10,0,11,12},{22,0,15,16},{38,0,6,13},{45,0,6,15},{52,0,8,15}};
        if(tier<1||tier>6)return null;
        int[] f=frames[tier-1];return new Image(Assets.Sprites.WARDS,f[0],f[1],f[2],f[3]);
    }
    static Image dm300(boolean charged){
        // Native 30x22 frames; determine row/column using actual atlas width.
        Image im=new Image(Assets.Sprites.DM300);
        int columns=im.texture.width/30,index=charged?10:0;
        im.frame(index%columns*30,index/columns*22,30,22);
        return im;
    }
    static Image fist(int index){
        Image im=new Image(Assets.Sprites.FISTS);
        int columns=im.texture.width/24;
        im.frame(index%columns*24,index/columns*17,24,17);
        return im;
    }
    static Image drone(int index){
        Image im=new Image(Assets.Sprites.DRONES);
        int columns=im.texture.width/16;
        im.frame(index%columns*16,index/columns*16,16,16);return im;
    }
    /** Original shipped boss atlas; native statue idle starts at frame 21,
     * ordinary idle at frame 0. No new asset or wire-controlled texture. */
    static final class GeomancerImage extends Image {
        GeomancerImage(boolean armored){
            super(Assets.Sprites.GNOLL_GEOMANCER);
            com.watabou.noosa.TextureFilm film=new com.watabou.noosa.TextureFilm(texture,12,16);
            frame(film.get(armored?21:0));
        }
    }
    static Image image(String name){
        if(name==null)return null;
        switch(name){
            case "AcidicSprite": return new Image(Assets.Sprites.SCORPIO,0,0,17,17);
            case "AlbinoSprite": return new Image(Assets.Sprites.RAT,0,0,16,15);
            case "BanditSprite": return new Image(Assets.Sprites.THIEF,0,0,12,13);
            case "BatSprite": return new Image(Assets.Sprites.BAT,0,0,15,15);
            case "BeeSprite": return new Image(Assets.Sprites.BEE,0,0,16,16);
            case "BlacksmithSprite": return new Image(Assets.Sprites.TROLL,0,0,13,16);
            case "BruteSprite": return new Image(Assets.Sprites.BRUTE,0,0,12,16);
            case "CausticSlimeSprite": return new Image(Assets.Sprites.SLIME,0,0,14,12);
            case "CrabSprite": return new Image(Assets.Sprites.CRAB,0,0,16,16);
            case "CrystalGuardianSprite": return new Image(Assets.Sprites.CRYSTAL_GUARDIAN,0,0,12,15);
            case "CrystalSpireSprite": return new Image(Assets.Sprites.CRYSTAL_SPIRE,0,0,24,41);
            case "CrystalWispSprite": return new Image(Assets.Sprites.CRYSTAL_WISP,0,0,12,14);
            case "DM100Sprite": return new Image(Assets.Sprites.DM100,0,0,16,14);
            case "DM200Sprite": return new Image(Assets.Sprites.DM200,0,0,21,18);
            case "DM201Sprite": return new Image(Assets.Sprites.DM200,0,0,21,18);
            case "DecoymanSprite": return new Image(Assets.Sprites.DECOY,0,0,12,15);
            case "NinjaLogSprite": return new Image(Assets.Sprites.NINJA_LOG,0,0,11,12);
            case "DiedTenguSprite": return new Image(Assets.Sprites.DIEDTENGU,0,0,14,16);
            case "DongyusangyuSprite": return new Image(Assets.Sprites.DONGYUSANGYU,0,0,16,16);
            case "DroneSprite": case "DronesSprite": return drone(0);
            case "FlashDroneSprite": return drone(36);
            case "LaserDroneSprite": return drone(72);
            case "AnesthesiaDroneSprite": return drone(108);
            case "RaidDroneSprite": return drone(144);
            case "ShockDroneSprite": return drone(180);
            case "ScoutDroneSprite": return drone(18);
            case "MirrorDroneSprite": return drone(54);
            case "ProtectDroneSprite": return drone(90);
            case "EscortDroneSprite": return drone(126);
            case "EarthGuardianSprite": return new Image(Assets.Sprites.GUARDIAN,0,0,12,15);
            case "ElementalSprite": return new Image(Assets.Sprites.ELEMENTAL,0,0,12,14);
            case "EyeBossSprite": return new Image(Assets.Sprites.EYEBOSS,0,0,16,18);
            case "EyeSprite": return new Image(Assets.Sprites.EYE,0,0,16,18);
            case "FetidRatSprite": return new Image(Assets.Sprites.RAT,0,0,16,15);
            case "FistSprite": return fist(0);
            case "Burning": return fist(0);
            case "Soiled": return fist(10);
            case "Rotting": return fist(20);
            case "Rusted": return fist(30);
            case "Bright": return fist(40);
            case "Dark": return fist(50);
            case "FungalCoreSprite": return new Image(Assets.Sprites.FUNGAL_CORE,0,0,27,27);
            case "SentrySprite": return new Image(Assets.Sprites.RED_SENTRY,0,0,8,15);
            case "FungalSentrySprite": return new Image(Assets.Sprites.FUNGAL_SENTRY,0,0,18,18);
            case "FungalSpinnerSprite": return new Image(Assets.Sprites.FUNGAL_SPINNER,0,0,16,16);
            case "GhostSprite": return new Image(Assets.Sprites.GHOST,0,0,14,15);
            case "GhoulSprite": return new Image(Assets.Sprites.GHOUL,0,0,12,14);
            case "GnollExileSprite": return new Image(Assets.Sprites.GNOLL,0,0,12,15);
            case "GnollGeomancerSprite": return new GeomancerImage(false);
            case "GnollGuardSprite": return new Image(Assets.Sprites.GNOLL_GUARD,0,0,12,16);
            case "GnollSapperSprite": return new Image(Assets.Sprites.GNOLL_SAPPER,0,0,12,15);
            case "GnollSprite": return new Image(Assets.Sprites.GNOLL,0,0,12,15);
            case "GnollTricksterSprite": return new Image(Assets.Sprites.GNOLL,0,0,12,15);
            case "GoldElementalSprite": return new Image(Assets.Sprites.GOLDELEMETAL,0,0,12,14);
            case "GoldGolemSprite": return new Image(Assets.Sprites.GOLDGOLEM,0,0,17,19);
            case "GolemSprite": return new Image(Assets.Sprites.GOLEM,0,0,17,19);
            case "GooSprite": return new Image(Assets.Sprites.GOO,0,0,20,14);
            case "GreatCrabSprite": return new Image(Assets.Sprites.CRAB,0,0,16,16);
            case "GreatDemonSprite": return new Image(Assets.Sprites.GREATDEMON,0,0,16,16);
            case "GreatShoperSprite": return new Image(Assets.Sprites.GREATSHOPER,0,0,15,16);
            case "GuardSprite": return new Image(Assets.Sprites.GUARD,0,0,12,16);
            case "HermitCrabSprite": return new Image(Assets.Sprites.CRAB,0,0,16,16);
            case "HawkSprite": return new Image(Assets.Sprites.SPIRIT_HAWK,0,0,15,15);
            case "HuntressBossSprite": return new Image(Assets.Sprites.HUNTRESSBOSS,0,0,12,15);
            case "ImpSprite": return new Image(Assets.Sprites.IMP,0,0,12,14);
            case "KingSprite": return new Image(Assets.Sprites.KING,0,0,16,16);
            case "LandPiranhaSprite": return new Image(Assets.Sprites.LANDPIRANHA,0,0,16,15);
            case "LarvaSprite": return new Image(Assets.Sprites.LARVA,0,0,12,8);
            case "LotusSprite": return new Image(Assets.Sprites.LOTUS,0,0,19,16);
            case "MimicCrocodileSprite": return new Image(Assets.Sprites.MIMIC_CROCODILE,0,0,16,16);
            case "TapirCrocodileSprite": return new Image(Assets.Sprites.TAPIR_CROCODILE,0,0,16,16);
            case "MimicSprite": return new Image(Assets.Sprites.MIMIC,0,0,16,16);
            case "MonkMasterSprite": return new Image(Assets.Sprites.MONKMASTER,0,0,16,16);
            case "MonkSprite": return new Image(Assets.Sprites.MONK,0,0,15,14);
            case "NecromancerSprite": return new Image(Assets.Sprites.NECRO,0,0,16,16);
            case "NewbornElementalSprite": return new Image(Assets.Sprites.ELEMENTAL,0,0,12,14);
            case "PhantomLandPiranhaSprite": return new Image(Assets.Sprites.LANDPIRANHA,0,0,16,16);
            case "PhantomPiranhaSprite": return new Image(Assets.Sprites.PIRANHA,0,0,12,16);
            case "PiranhaSprite": return new Image(Assets.Sprites.PIRANHA,0,0,12,16);
            case "PylonSprite": return new Image(Assets.Sprites.PYLON,0,0,10,20);
            case "RatKingSprite": return new Image(Assets.Sprites.RATKING,0,0,16,17);
            case "RatSprite": return new Image(Assets.Sprites.RAT,0,0,16,15);
            case "RipperSprite": return new Image(Assets.Sprites.RIPPER,0,0,15,14);
            case "RipperBossSprite": return new Image(Assets.Sprites.RIPPERBOSS,0,0,15,15);
            case "RogueBossSprite": return new Image(Assets.Sprites.ROGUEBOSS,0,0,12,15);
            case "RotHeartSprite": return new Image(Assets.Sprites.ROT_HEART,0,0,16,16);
            case "RotLasherSprite": return new Image(Assets.Sprites.ROT_LASH,0,0,12,16);
            case "ScorpioBossSprite": return new Image(Assets.Sprites.SCORPIOBOSS,0,0,17,17);
            case "ScorpioSprite": return new Image(Assets.Sprites.SCORPIO,0,0,17,17);
            case "SeniorSprite": return new Image(Assets.Sprites.MONK,0,0,15,14);
            case "ShamanSprite": return new Image(Assets.Sprites.SHAMAN,0,0,12,15);
            case "SheepSprite": return new Image(Assets.Sprites.SHEEP,0,0,16,15);
            case "ShieldedSprite": return new Image(Assets.Sprites.BRUTE,0,0,12,16);
            case "ShopkeeperSprite": return new Image(Assets.Sprites.KEEPER,0,0,14,14);
            case "SkeletonSprite": return new Image(Assets.Sprites.SKELETON,0,0,12,15);
            case "SlimeSprite": return new Image(Assets.Sprites.SLIME,0,0,14,12);
            case "SlimeMucusSprite": return new Image(Assets.Sprites.SLIMEMUCUS,0,0,20,16);
            case "SnakeSprite": return new Image(Assets.Sprites.SNAKE,0,0,12,11);
            case "SpectralNecromancerSprite": return new Image(Assets.Sprites.NECRO,0,0,16,16);
            case "SpinnerSprite": return new Image(Assets.Sprites.SPINNER,0,0,16,16);
            case "RuneSpinnerSprite": return new Image(Assets.Sprites.RUNE_SPINNER,0,0,16,16);
            case "StatueSprite": return new Image(Assets.Sprites.STATUE,0,0,12,15);
            case "SuccbossSprite": return new Image(Assets.Sprites.SUCCBOSS,0,0,12,15);
            case "SuccubusSprite": return new Image(Assets.Sprites.SUCCUBUS,0,0,12,15);
            case "SwarmSprite": return new Image(Assets.Sprites.SWARM,0,0,16,16);
            case "TenguSprite": return new Image(Assets.Sprites.TENGU,0,0,14,16);
            case "ThiefSprite": return new Image(Assets.Sprites.THIEF,0,0,12,13);
            case "ThymorSprite": return new Image(Assets.Sprites.THYMOR,0,0,12,15);
            case "TormentedSpiritSprite": return new Image(Assets.Sprites.WRAITH,0,0,14,15);
            case "UndeadSprite": return new Image(Assets.Sprites.UNDEAD,0,0,12,16);
            case "VaultMirrorSprite": return new Image(Assets.Sprites.VAULT_MIRROR,0,0,16,23);
            case "VaultTokenDoorSprite": return new Image(Assets.Sprites.VAULT_TOKENS_DOOR,0,0,16,16);
            case "WandmakerSprite": return new Image(Assets.Sprites.MAKER,0,0,12,14);
            case "WarlockSprite": return new Image(Assets.Sprites.WARLOCK,0,0,12,15);
            case "WarriorBossSprite": return new Image(Assets.Sprites.WARRIORBOSS,0,0,12,15);
            case "WraithSprite": return new Image(Assets.Sprites.WRAITH,0,0,14,15);
            case "YogSprite": return new Image(Assets.Sprites.YOG,0,0,20,19);
            default: return null;
        }
    }
    private CoopNativeSpriteCatalog(){}
}
