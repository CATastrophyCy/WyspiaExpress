package org.cat.express.wyspiaexpress.config;

import blue.endless.jankson.Comment;
import org.cat.express.wyspiaexpress.shop.EnumShopEntry;

import java.util.ArrayList;
import java.util.List;

public class RoleConfig {
    // mine
    @Comment("Config options for COPYCAT")
    public CopycatConfig copycatConfig = new CopycatConfig();
    @Comment("Config options for NOTE_TAKER")
    public NoteTakerConfig noteTakerConfig = new NoteTakerConfig();
    @Comment("Config options for OUTLAW")
    public OutlawConfig outlawConfig = new OutlawConfig();
    @Comment("Config options for EDGE_LORD")
    public EdgeLordConfig edgeLordConfig = new EdgeLordConfig();
    @Comment("Config options for GAMBLER")
    public GamblerConfig  gamblerConfig = new GamblerConfig();
    @Comment("Config options for LICH")
    public LichConfig lichConfig = new LichConfig();
    @Comment("Config options for CULT_LEADER")
    public CultLeaderConfig cultLeaderConfig = new CultLeaderConfig();
    @Comment("Config options for EDDIE_WAFFLES")
    public EddieWafflesConfig eddieWafflesConfig = new EddieWafflesConfig();

    @Comment("Config options for LOVERS (one spawn is one pair)")
    public LoversConfig loversConfig = new LoversConfig();

    @Comment("Config options for HITMAN")
    public HitmanConfig hitmanConfig = new HitmanConfig();


    // wathe
    @Comment("Config options for VIGILANTE")
    public VigilanteConfig vigilanteConfig = new VigilanteConfig();

    // Starry Express
    public StarryExpressRoles starryExpress = new StarryExpressRoles();
    // Stupid Express
    public StupidExpressRoles stupidExpress = new StupidExpressRoles();
    // Noelle's roles
    public NoellesRoles noellesRoles = new NoellesRoles();
    // Kin's wathe
    public KinsWatheRoles kinsWatheRoles = new KinsWatheRoles();

    // Mine
    public static class HitmanConfig {
        @Comment("Basic role configuration. The shop here is used in stage 1")
        public RoleBasicConfig basic = new RoleBasicConfig();

        @Comment("Coins received for killing your target")
        @ConfigRange(min = 0, max = 2147483647)
        public int targetReward;

        @Comment("Can pick up revolvers in both stages")
        public boolean canPickUpGuns;

        @Comment("Can use active instinct before finishing the first contract")
        public boolean stage1Instinct;

        public boolean enableTargetReroll = true;

        @ConfigRange(min = 0, max = Integer.MAX_VALUE)
        public int targetRerollCost = 50;

        @Comment("Target reroll cooldown in seconds")
        @ConfigRange(min = 0, max = 107374182)
        public int targetRerollCooldown = 120;

        @Comment("Shop used in stage 2. Uses basic.enableShop")
        public List<String> stage2ShopEntries = new ArrayList<>();
    }

    public static class LoversConfig {
        @Comment("Basic role configuration for Lover 1")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Teleport cooldown, in seconds")
        @ConfigRange(min = 0, max = 107374182)
        public int cooldown = 60;

        @Comment("Config options for LOVER_2. Pair spawn rules use Lover 1")
        public Lover2Config lover2Config = new Lover2Config();

        public static class Lover2Config {
            @Comment("Basic role configuration for Lover 2")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
    }

    public static class CopycatConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
    }
    public static class NoteTakerConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
    }
    public static class OutlawConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Ability cooldown, in seconds")
        public int cooldown = 90;

        @Comment("Enable ability sound effect. If disabled, only the Outlaw can hear it")
        public boolean enableAbilitySound = true;

        @Comment("Ability sound effect volumen")
        public float volume = 1.0f;

        @Comment("Ability cost, in coins")
        public int cost = 75;

        @Comment("Ability self stun duration, in ticks")
        public int selfStunDuration = 40;

    }
    public static class EdgeLordConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
    }
    public static class GamblerConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Miss chance")
        public double missChance = 0.33;

        @Comment("Good pool chance")
        public double goodPoolChance = 0.30;

        @Comment("Good pool")
        public List<EnumShopEntry> goodPool = List.of( EnumShopEntry.KNIFE,
                EnumShopEntry.MEDICAL_KIT, EnumShopEntry.MASTER_KEY, EnumShopEntry.PAN, EnumShopEntry.WRENCH, EnumShopEntry.CAPTURE_DEVICE);

        @Comment("Bad pool")
        public List<EnumShopEntry> badPool = List.of( EnumShopEntry.NOTE,
                EnumShopEntry.FIRECRACKER, EnumShopEntry.MEGAPHONE);

        @Comment("Miss compensation coin")
        public int missCompensationCoin = 0;

    }
    public static class LichConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Additional revive. Note the LICH can't revive when the number of alive killers is greater or equal to {Starting killer amount + this number}")
        public int additionalRevive = 1;

        @Comment("Cooldown for the ability, in seconds")
        public int cooldown = 90;

        @Comment("Cooldown for the ability at game start, in seconds")
        public int startingCooldown = 90;

        @Comment("Range to activate ability")
        public double range = 3.0;

        @Comment("Revive stun duration, in ticks")
        public int stun = 100;

        @Comment("The amount of coin revived player starts with")
        public int startingCoin = 75;

        @Comment("Configuration for their GHOUL")
        public LichGhoulConfig ghoulConfig = new LichGhoulConfig();

        // Lich revived roles
        public static class LichGhoulConfig {
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
    }
    public static class CultLeaderConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Enable conversion by staying close at players")
        public boolean enableConversion = true;

        @Comment("Cooldown for the revive ability, in seconds")
        public int cooldown = 120;

        @Comment("Amount of cumulative time, in ticks, it takes to convert a player")
        public int conversionTime = 600;

        @Comment("Amount of conversion you will gain after killing a cultist. 0.3 means 30%")
        @ConfigRange(min = 0, max = 1)
        public double cultistDeathConversion = 0;

        @Comment("Conversion range, in blocks")
        public double conversionRange = 3.0;

        @Comment("Revive stun duration, in ticks")
        public int stun = 100;

        @Comment("The amount of coin rewarded when you convert a player")
        public int conversionReward = 50;

        @Comment("The amount of coin converted player starts with")
        public int startingCoin = 150;

        @Comment("Configuration for their CULTIST")
        public CultistConfig cultistConfig = new CultistConfig();

        // Lich revived roles
        public static class CultistConfig {
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
    }
    public static class EddieWafflesConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
        @Comment("Cooldown for the ability, in seconds")
        public int cooldown = 5;

        @Comment("Whether spectator last voicechat group for their ability. Setting this to false will keep the default behaviour of just hearing nearby spectators")
        public boolean useSpectatorVoicechat = true;

    }

    // wathe

    public static class VigilanteConfig {
        @Comment("Basic role configuration")
        public RoleBasicConfig basic = new RoleBasicConfig();
    }

    // Starry Express
    public static class StarryExpressRoles{
        @Comment("Config options for MUZZLER")
        public MuzzlerConfig muzzlerConfig = new MuzzlerConfig();

        @Comment("Config options for STARSTRUCK")
        public StarstruckConfig starstruckConfig = new StarstruckConfig();

        public static class MuzzlerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Enable payout per muzzled players. Morphling share this config value")
            public boolean enablePayout = false;

            @Comment("Amount of coin Muzzled player add to Muzler every 10 seconds. Morphlinh share this config value")
            public int muzzledPayout = 5;

        }
        public static class StarstruckConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Enable ability sound")
            public boolean enableAbilitySound = false;

            @Comment("Enable ability particle effects")
            public boolean enableAbilityParticleEffects = false;

            @Comment("Enable persistent particle effects during ability")
            public boolean enablePersistentParticleEffects = false;

        }
    }

    // Stupid Express
    public static class StupidExpressRoles{
        @Comment("Config options for NECROMANCER, from Stupid Express")
        public NecromancerConfig necromancerConfig = new NecromancerConfig();

        @Comment("Config options for AVARICIOUS")
        public AvariciousConfig avariciousConfig = new AvariciousConfig();

        @Comment("Config options for AMNESIAC")
        public AmnesiacConfig amnesiacConfig = new AmnesiacConfig();

        @Comment("Config options for THIEF")
        public ThiefConfig thiefConfig = new ThiefConfig();

        @Comment("Config options for ARSONIST")
        public ArsonistConfig arsonistConfig = new ArsonistConfig();

        public static class NecromancerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
        public static class AvariciousConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();

            @Comment("Amount of coin received every minute for each living player nearby")
            @ConfigRange(min = 0, max = Integer.MAX_VALUE)
            public int payoutPerPlayer = 30;
        }
        public static class AmnesiacConfig{
            public boolean canTakeNonCivilianRoles = true;
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
        public static class ThiefConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Cooldown, in seconds, when failing a steal (target has no stealable item)")
            public int failCooldown = 30;

            @Comment("Cooldown, in seconds, when stealing an item")
            public int cooldown = 45;

            @Comment("Distance, for client, to start rendering thief crosshair")
            public double clientDistance = 1.5;

            @Comment("Distance, for server, to validate a steal")
            public double serverDistance = 1.8;

        }
        public static class ArsonistConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
    }
    // Noelle's role
    public static class NoellesRoles{
        @Comment("Config options for MORPHLING")
        public MorphlingConfig morphlingConfig = new MorphlingConfig();

        @Comment("Config options for PHANTOM")
        public PhantomConfig phantomConfig = new PhantomConfig();

        @Comment("Config options for SWAPPER")
        public SwapperConfig swapperConfig = new SwapperConfig();

        @Comment("Config options for NOISE_MAKER")
        public NoiseMakerConfig noiseMakerConfig = new NoiseMakerConfig();

        @Comment("Config options for CORONER")
        public CoronerConfig coronerConfig = new CoronerConfig();

        @Comment("Config options for CONDUCTOR")
        public ConductorConfig conductorConfig = new ConductorConfig();

        @Comment("Config options for RECALLER")
        public RecallerConfig recallerConfig = new RecallerConfig();

        @Comment("Config options for BARTENDER")
        public BartenderConfig bartenderConfig = new BartenderConfig();

        @Comment("Config options for TRAPPER")
        public TrapperConfig trapperConfig = new TrapperConfig();

        @Comment("Config options for MIMIC")
        public MimicConfig mimicConfig = new MimicConfig();

        @Comment("Config options for VULTURE")
        public VultureConfig vultureConfig = new VultureConfig();

        @Comment("Config options for EXECUTIONER")
        public ExecutionerConfig executionerConfig = new ExecutionerConfig();

        public static class MorphlingConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();

            @Comment("Cooldown after the disguise ends, in seconds")
            @ConfigRange(min = 0, max = 107374182)
            public int cooldown = 20;

            @Comment("Disguise duration, in seconds")
            @ConfigRange(min = 1, max = 107374182)
            public int duration = 35;
        }

        public static class PhantomConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Ability cooldown, in seconds")
            public int cooldown = 150;

            @Comment("Ability duration, in seconds")
            public int duration = 30;

            @Comment("Whether phantom would lose invisibility after killing (poison won't trigger)")
            public boolean loseInvisibilityWhenKill = true;


        }

        public static class SwapperConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class NoiseMakerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class CoronerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class ConductorConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class RecallerConfig {
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class BartenderConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class TrapperConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class MimicConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class VultureConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Minimum number of bodies required to become a killer")
            @ConfigRange(min = 1, max = Integer.MAX_VALUE)
            public int minimumRequirement = 2;
            @Comment("Maximum number of bodies required to become a killer")
            @ConfigRange(min = 1, max = Integer.MAX_VALUE)
            public int maximumRequirement = 4;
            @Comment("Enable instinct before becoming a killer")
            public boolean enableInstinct;
        }

        public static class ExecutionerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Executioner coin reward after their target dies from revolver by non killer")
            public int reward = 150;

            @Comment("Enable instinct before becoming a killer")
            public boolean enableInstinct;

        }

    }


    // Kin's wathe

    public static class KinsWatheRoles{
        @Comment("Config options for BODYMAKER")
        public BodymakerConfig bodymakerConfig = new BodymakerConfig();

        @Comment("Config options for CLEANER")
        public CleanerConfig cleanerConfig = new CleanerConfig();

        @Comment("Config options for HUNTER")
        public HunterConfig hunterConfig = new HunterConfig();

        @Comment("Config options for KIDNAPPER")
        public KidnapperConfig kidnapperConfig = new KidnapperConfig();

        @Comment("Config options for DRUGMAKER")
        public DrugmakerConfig drugmakerConfig = new DrugmakerConfig();

        @Comment("Config options for DETECTIVE")
        public DetectiveConfig detectiveConfig = new DetectiveConfig();

        @Comment("Config options for JUDGE")
        public JudgeConfig judgeConfig = new JudgeConfig();

        @Comment("Config options for BELLRINGER")
        public BellringerConfig bellringerConfig = new BellringerConfig();

        @Comment("Config options for ROBOT")
        public RobotConfig robotConfig = new RobotConfig();

        @Comment("Config options for PHYSICIAN")
        public PhysicianConfig physicianConfig = new PhysicianConfig();

        @Comment("Config options for TECHNICIAN")
        public TechnicianConfig technicianConfig = new TechnicianConfig();

        @Comment("Config options for COOK")
        public CookConfig cookConfig = new CookConfig();

        @Comment("Config options for HACKER")
        public HackerConfig hackerConfig = new HackerConfig();

        @Comment("Config options for DREAMER")
        public DreamerConfig dreamerConfig = new DreamerConfig();

        @Comment("Config options for LICENSED_VILLAIN")
        public LicensedVillainConfig licensedVillainConfig = new LicensedVillainConfig();

        public static class BodymakerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class CleanerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class HunterConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class KidnapperConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class DrugmakerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class DetectiveConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
        public static class JudgeConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();

            @Comment("Cooldown in seconds before any Judge can mark the same player again. 0 disables it")
            @ConfigRange(min = 0, max = 107374182)
            public int targetCooldown = 60;
        }

        public static class BellringerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class RobotConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Tell the Robot when their immunity cancels poison in food or a drink")
            public boolean poisonImmunityMessage = true;
        }

        public static class PhysicianConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("See poisoned players with instinct")
            public boolean seePoisonedPlayers = true;
        }

        public static class TechnicianConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class CookConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }

        public static class HackerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Enable instinct")
            public boolean enableInstinct = false;

        }

        public static class DreamerConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
            @Comment("Enable dream imprint tp to its applier")
            public boolean enableDreamImprintTeleport = false;

            @Comment("Minimum delusion requirement")
            public int minimumRequirement = 2;

            @Comment("Maximum delusion requirement")
            public int maximumRequirement = 4;

            @Comment("Coins gained when the Dreamer becomes a killer")
            @ConfigRange(min = 0, max = Integer.MAX_VALUE)
            public int promotionReward = 100;

            @Comment("Enable instinct")
            public boolean enableInstinct = false;

        }
        public static class LicensedVillainConfig{
            @Comment("Basic role configuration")
            public RoleBasicConfig basic = new RoleBasicConfig();
        }
    }

}
