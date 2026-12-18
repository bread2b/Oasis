package com.WOA.Oasis.collect;

import static com.WOA.Oasis.collect.CollectLocation.*;
import static com.WOA.Oasis.collect.CollectibleCategory.*;
import static com.WOA.Oasis.collect.Rarity.*;

import com.WOA.Oasis.tools.ToolType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 30 件收藏品的静态目录（定版清单，批2 定稿获取分布）。
 * 顺序 = 类别顺序 × 清单顺序，也是图鉴格子的顺序。品牌/型号全部虚构。
 * 加/改条目只动下面的 static 块；CollectibleCatalog 自身的不变量由 headless 测试保证（30 件、8 类、唯一编号…）。
 */
public final class CollectibleCatalog {

    private static final List<CollectibleDef> ALL;
    private static final Map<String, CollectibleDef> BY_ID = new LinkedHashMap<>();

    private CollectibleCatalog() {}

    public static List<CollectibleDef> all() { return ALL; }

    public static int size() { return ALL.size(); }

    /** @return 未知 id 返回 null */
    public static CollectibleDef get(String id) { return id == null ? null : BY_ID.get(id); }

    public static boolean exists(String id) { return get(id) != null; }

    public static List<CollectibleDef> byCategory(CollectibleCategory c) {
        List<CollectibleDef> out = new ArrayList<>();
        for (CollectibleDef d : ALL) if (d.category == c) out.add(d);
        return out;
    }

    public static int count(CollectibleCategory c) { return byCategory(c).size(); }

    public static int count(Rarity r) {
        int n = 0;
        for (CollectibleDef d : ALL) if (d.rarity == r) n++;
        return n;
    }

    static {
        List<CollectibleDef> l = new ArrayList<>();

        // ================= 电子设备 Electronics =================
        l.add(new CollectibleDef.Builder("camcorder_1987", ELECTRONICS)
            .name("1987 Handheld Camcorder", "1987掌上摄像机").rarity(LEGENDARY)
            .spec("Lumenvox LV-8 Pocketcam", "1987", "Excellent", "LV8-870214-0031")
            .desc("Palm-sized, tape-loaded, and still holding someone's long-ago birthday party. "
                + "The first camcorder small enough to smuggle into a cinema.")
            .found(RADIO_VAULT, "Recovered from the sealed radio vault",
                "Locked away with the old station's secrets. Photo evidence opens the door.")
            .build());
        l.add(new CollectibleDef.Builder("handheld_console", ELECTRONICS)
            .name("Retro Handheld Console", "复古掌上游戏机").rarity(RARE)
            .spec("Brightbyte GP-90 Pocket Player", "1991", "Fair", "BB-GP90-4417")
            .desc("Four shades of green and a speaker that buzzes like a trapped wasp. "
                + "The batteries leaked years ago, but the cartridge still smells like summer.")
            .found(DUNE_DIG, "Dug up with the Metal Detector",
                "Something metallic is buried in the dunes near home.")
            .build());
        l.add(new CollectibleDef.Builder("cassette_player", ELECTRONICS)
            .name("Cassette Player", "磁带随身听").rarity(RARE)
            .spec("Auralite WS-40 Stroller", "1984", "Good", "AU-WS40-208819")
            .desc("Orange foam headphones and a mixtape labelled 'SUMMER - DON'T TAPE OVER' in blue ballpoint. "
                + "It still spins.")
            .found(BEACH_CACHE, "Dug out of the buried cache",
                "A stash buried near a lone palm on the south shore.")
            .build());
        l.add(new CollectibleDef.Builder("mini_crt_tv", ELECTRONICS)
            .name("Mini CRT Television", "迷你CRT电视").rarity(COMMON)
            .spec("Vantro MT-5 Portable", "1989", "Worn", "VT-MT5-593026")
            .desc("Five inches of glass and static. Rabbit-ear antenna included, picture quality not.")
            .found(RUINS_HALL, "Found in the abandoned hall",
                "An old set gathering dust inside the ruins.")
            .build());

        // ================= 交通工具 Vehicles =================
        l.add(new CollectibleDef.Builder("vintage_scooter", VEHICLES)
            .name("Vintage Scooter", "复古踏板摩托车").rarity(RARE).large()
            .spec("Corsa Lunaro LS-125", "1968", "Weathered", "CL-125-6800417")
            .desc("Two-tone cream and teal with a flat tyre and a sun-bleached seat. "
                + "Somebody rode this to the island in 1968 and never rode it home.")
            .found(RUINS_GARAGE, "Wheeled out of the ruined garage",
                "Parked in a crumbling garage. Too big for a backpack.")
            .build());
        l.add(new CollectibleDef.Builder("motorboat", VEHICLES)
            .name("Motorboat", "摩托艇").rarity(RARE).large()
            .spec("Halcyon Marine Wavecutter 16", "1979", "Fair", "HM-WC16-79-0238")
            .desc("Fibreglass hull, a 40-horse outboard, and a bumper sticker reading "
                + "'Gone Fishin' (Back Never)'.")
            .found(LAGOON_DOCK, "Hauled from the lagoon shallows",
                "Moored where the lagoon meets the shore. It will need hauling.")
            .build());
        l.add(new CollectibleDef.Builder("plane_propeller", VEHICLES)
            .name("Airplane Propeller", "老式飞机螺旋桨").rarity(EPIC).large()
            .spec("Aerostar Twin-Blade W-72", "1943", "Corroded", "AS-W72-1943-0116")
            .desc("Two wooden blades from a prop plane that came down in the trees. "
                + "The tips are splintered but the brass edging still gleams.")
            .found(CRASH_SITE, "Pulled from the wreckage",
                "Wreckage somewhere in the thick of the jungle.")
            .build());

        // ================= 奢侈品 Luxury =================
        l.add(new CollectibleDef.Builder("mechanical_watch", LUXURY)
            .name("Mechanical Wristwatch", "机械腕表").rarity(COMMON)
            .spec("Chronoval Diver 300", "1976", "Good", "CV-D300-176554")
            .desc("Self-winding, with a cracked crystal and a second hand that still sweeps. "
                + "The strap smells faintly of sunscreen.")
            .found(BEACH, "Spotted among the driftwood",
                "Glinting somewhere along the shoreline.")
            .build());
        l.add(new CollectibleDef.Builder("pearl_necklace", LUXURY)
            .name("Pearl Necklace", "珍珠项链").rarity(EPIC)
            .spec("Maison Verelle Opera Strand", "1958", "Excellent", "MV-OS-58-0072")
            .desc("Sixty-four matched pearls on silk thread, still lustrous after decades underwater. "
                + "The clasp is a tiny seahorse.")
            .found(SHIPWRECK, "Salvaged from a stateroom safe",
                "A lady's jewellery, locked in a wreck beneath the lagoon.")
            .build());
        l.add(new CollectibleDef.Builder("limited_sneakers", LUXURY)
            .name("Limited Edition Sneakers", "限量球鞋").rarity(RARE)
            .spec("Stridex Court King '94", "1994", "Mint", "ST-CK94-L-00877")
            .desc("A numbered release in a waterproof duffel, still box-fresh. "
                + "The kind of pair kids saved all summer to afford.")
            .found(SHIPWRECK, "Salvaged from the cargo hold",
                "Sealed in a duffel in the wreck's cargo hold.")
            .build());
        l.add(new CollectibleDef.Builder("gold_fountain_pen", LUXURY)
            .name("Gold Fountain Pen", "金质钢笔").rarity(RARE)
            .spec("Bellamy & Roe Statesman 18K", "1962", "Excellent", "BR-ST18-620931")
            .desc("18-karat nib, engraved 'To Arthur, on your retirement.' It still writes a perfect line.")
            .found(BEACH_CACHE, "Dug out of the buried cache",
                "A stash buried near a lone palm on the south shore.")
            .build());

        // ================= 古董 Antiques =================
        l.add(new CollectibleDef.Builder("spanish_coin", ANTIQUES)
            .name("Spanish Gold Coin", "西班牙金币").rarity(RARE)
            .spec("Eight Escudos Doubloon", "1715", "Good", "ES-8E-1715-044")
            .desc("A heavy gold doubloon, clipped at the edge, from a treasure fleet that never made port.")
            .found(BEACH_CACHE, "Dug out of the buried cache",
                "A stash buried near a lone palm on the south shore.")
            .build());
        l.add(new CollectibleDef.Builder("nautical_chart", ANTIQUES)
            .name("Nautical Chart", "航海图").rarity(EPIC)
            .spec("Hollis & Crane Survey Sheet 12", "1792", "Fair", "HC-S12-1792-0455")
            .desc("Hand-inked soundings, a compass rose, and a coffee ring from some captain's mug. "
                + "One bay is circled in red.")
            .found(WATCHTOWER, "Found in the watchtower's chest",
                "Kept up high, where a lookout would read it.")
            .build());
        l.add(new CollectibleDef.Builder("bronze_statue", ANTIQUES)
            .name("Bronze Statue", "青铜雕像").rarity(LEGENDARY).large()
            .spec("Atelier Marchetti 'The Wayfarer'", "1923", "Good, green patina", "AM-WF-23-009/12")
            .desc("A life-size figure shading its eyes against the sun, looking out to sea. "
                + "Someone hid it very well.")
            .found(RADIO_VAULT, "Wheeled out of the radio vault",
                "Too heavy to carry, hidden behind the station's sealed door.")
            .build());
        l.add(new CollectibleDef.Builder("brass_astrolabe", ANTIQUES)
            .name("Brass Astrolabe", "星盘").rarity(EPIC)
            .spec("Kellen & Voss Mariner's Astrolabe", "1620", "Fair", "KV-MA-1620-003")
            .desc("The rings still turn with a whisper; the engraved star names have worn smooth.")
            .found(SHIPWRECK, "Salvaged from the captain's cabin",
                "Deep in a dark cabin of the wreck. You will want a light.")
            .alsoNeeds(ToolType.HEADLAMP)
            .build());

        // ================= 自然收藏 Natural Finds =================
        l.add(new CollectibleDef.Builder("emerald_crystal", NATURE)
            .name("Raw Emerald", "祖母绿原石").rarity(EPIC)
            .spec("Uncut Cluster AA-7", "Ancient (geological)", "Rough, vivid", "NF-EM-AA7-0391")
            .desc("A fist of deep green crystal still wearing its rock jacket. "
                + "Hold it under a headlamp and the whole cave turns green.")
            .found(CAVE, "Pried from the cave wall",
                "Glitters in the dark, far from daylight.")
            .build());
        l.add(new CollectibleDef.Builder("ammonite_fossil", NATURE)
            .name("Ammonite Fossil", "菊石化石").rarity(COMMON)
            .spec("Perisphinctes-type spiral, 14 cm", "c. 160 million yrs", "Good", "NF-AM-14-0217")
            .desc("A perfect coiled spiral in grey stone. "
                + "Fits in your palm like a very old, very heavy cinnamon roll.")
            .found(CAVE, "Found embedded in cave rock",
                "Set in stone somewhere in the dark.")
            .build());
        l.add(new CollectibleDef.Builder("rare_butterfly", NATURE)
            .name("Rare Butterfly Specimen", "稀有蝴蝶标本").rarity(RARE)
            .spec("Azure Moonwing, Night Form", "Pinned 1991", "Pristine", "NF-AMW-91-0004")
            .desc("Wings the electric blue of a CRT screen at 3 a.m. It only flutters out after dark.")
            .found(JUNGLE, "Netted in the jungle at night",
                "Only appears in the jungle after dark.")
            .build());
        l.add(new CollectibleDef.Builder("golden_conch", NATURE)
            .name("Golden Conch", "金色海螺").rarity(COMMON)
            .spec("Golden Queen Conch", "Shell, c. 1990", "Polished by surf", "NF-GC-0110")
            .desc("A spiral shell the colour of honey. Hold it to your ear and you almost hear a radio tuning.")
            .found(BEACH, "Picked up on the sand",
                "Lies in plain sight on the beach.")
            .build());

        // ================= 专业装备 Pro Gear =================
        l.add(new CollectibleDef.Builder("brass_diving_helmet", PRO_GEAR)
            .name("Brass Diving Helmet", "黄铜潜水头盔").rarity(RARE)
            .spec("Deepwell Mk. IV Hard-Hat", "1952", "Corroded, restorable", "DW-MK4-52-0188")
            .desc("Twelve bolts, three portholes, and a faint smell of the sea. "
                + "Whoever wore this once walked the seabed.")
            .found(SHIPWRECK, "Salvaged from the equipment locker",
                "Stowed in a lightless room of the wreck.")
            .alsoNeeds(ToolType.HEADLAMP)
            .build());
        l.add(new CollectibleDef.Builder("night_vision_monocular", PRO_GEAR)
            .name("Night-Vision Monocular", "夜视单筒镜").rarity(RARE)
            .spec("Noctis NV-2 Gen-1", "1991", "Good", "NO-NV2-91-5520")
            .desc("Green phosphor glow, a rubber eyecup, and a battery door held shut with tape. "
                + "Everything looks like a spy movie.")
            .found(WATCHTOWER, "Found in the watchtower's chest",
                "Kept up high, where a lookout would keep it.")
            .build());
        l.add(new CollectibleDef.Builder("sonar_detector", PRO_GEAR)
            .name("Sonar Detector", "声呐探测仪").rarity(RARE)
            .spec("Echolot SD-300 Fishfinder", "1989", "Good", "EL-SD300-89-1147")
            .desc("An amber LCD showing depth in feet and a ping that never quite stops. "
                + "Whoever left it here was listening for something.")
            .found(RADIO_VAULT, "Recovered from the sealed radio vault",
                "Locked away with the old station's secrets. Photo evidence opens the door.")
            .build());

        // ================= 娱乐物品 Entertainment =================
        l.add(new CollectibleDef.Builder("vinyl_record", ENTERTAINMENT)
            .name("Vinyl Record", "黑胶唱片").rarity(COMMON)
            .spec("'Tropic Static' LP, first pressing", "1978", "Very Good", "TS-LP-78-31205")
            .desc("A lounge-jazz LP in a sun-faded sleeve. Side B has a hidden track nobody ever found.")
            .found(HOUSE_YARD, "Found in a washed-up crate",
                "A crate near your own front door.")
            .build());
        l.add(new CollectibleDef.Builder("electric_guitar", ENTERTAINMENT)
            .name("Electric Guitar", "电吉他").rarity(COMMON)
            .spec("Redline Starfall ES-6", "1986", "Well played", "RL-SF6-86-2294")
            .desc("A cherry-red body covered in stickers from bands that no longer exist. "
                + "Two strings are missing; the attitude is intact.")
            .found(RUINS_HALL, "Found in the abandoned hall",
                "Left behind in the ruins, next to a dusty stage.")
            .build());
        l.add(new CollectibleDef.Builder("arcade_cabinet", ENTERTAINMENT)
            .name("Arcade Cabinet", "街机柜").rarity(RARE).large()
            .spec("Zenith Amusements 'Star Raider' Upright", "1983", "Fair", "ZA-SR-83-0412")
            .desc("Stiff joystick, rusted coin door, and a high-score screen reading 'AAA 999,999'. "
                + "Plugging it in feels like a dare.")
            .found(RUINS_GARAGE, "Wheeled out of the ruined garage",
                "Humming faintly in a crumbling garage. Too big for a backpack.")
            .build());
        l.add(new CollectibleDef.Builder("movie_poster_tube", ENTERTAINMENT)
            .name("Movie Poster Tube", "电影海报筒").rarity(COMMON)
            .spec("Reelhouse One-Sheet, 'Midnight Harbor'", "1992", "Fine, rolled", "RH-MH-92-6670")
            .desc("A cardboard tube holding a rolled poster for a thriller nobody remembers. "
                + "The tagline: 'Some tides don't turn back.'")
            .found(WATCHTOWER, "Found in the watchtower's chest",
                "Left up high, with the lookout's things.")
            .build());

        // ================= 特殊收藏 Special =================
        l.add(new CollectibleDef.Builder("meteorite_fragment", SPECIAL)
            .name("Meteorite Fragment", "陨石碎片").rarity(EPIC)
            .spec("Iron-Nickel Chunk, 3.2 kg", "Fell c. 1900", "Crust intact", "SP-FN-3K2-0007")
            .desc("Black, pitted and heavier than it looks. It is a little warm, even in the shade.")
            .found(CRATER, "Picked from the crater floor",
                "In a scorched hollow somewhere inland.")
            .build());
        l.add(new CollectibleDef.Builder("shipwreck_bell", SPECIAL)
            .name("Shipwreck Bell", "沉船船钟").rarity(RARE)
            .spec("Ship's Bell 'MARGUERITE'", "1912", "Encrusted", "SP-BELL-1912-001")
            .desc("Engraved 'MARGUERITE - 1912'. One clang underwater carries farther than you'd think.")
            .found(SHIPWRECK, "Unbolted from the wreck's deck",
                "Still hanging on the wreck, under the waves.")
            .build());
        l.add(new CollectibleDef.Builder("weather_device", SPECIAL)
            .name("Experimental Weather Device", "实验性气象装置").rarity(EPIC)
            .spec("Meridian Labs Prototype MX-1", "1996", "Prototype, working", "ML-MX1-96-P003")
            .desc("Anemometer, barometer and a dish no one can explain, wired to a battery pack marked "
                + "'DO NOT OPEN'. The needle points at tomorrow.")
            .found(WATCHTOWER, "Found in the watchtower's chest",
                "Bolted to the top of something tall.")
            .build());
        l.add(new CollectibleDef.Builder("crystal_skull", SPECIAL)
            .name("Crystal Skull", "水晶头骨").rarity(LEGENDARY)
            .spec("Clear Quartz, life-size", "Unknown", "Flawless", "SP-CS-0001")
            .desc("A clear quartz skull whose eyes seem to follow your headlamp beam. "
                + "The cave hums when you hold it.")
            .found(CAVE, "Lifted from the cave's inner chamber",
                "The deepest chamber of the dark cave.")
            .build());

        for (CollectibleDef d : l) BY_ID.put(d.id, d);
        ALL = Collections.unmodifiableList(l);
    }
}
