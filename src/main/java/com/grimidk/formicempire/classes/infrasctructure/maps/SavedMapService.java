package com.grimidk.formicempire.classes.infrasctructure.maps;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import com.grimidk.formicempire.classes.constants.critter.ant.AntSpecies;
import com.grimidk.formicempire.classes.constants.dynasty.DynastyTitle;
import com.grimidk.formicempire.classes.constants.unlocks.Upgrade;
import com.grimidk.formicempire.classes.entities.dynasty.Colony;
import com.grimidk.formicempire.classes.entities.dynasty.Dynasty;
import com.grimidk.formicempire.classes.entities.services.dynasty.DynastyNamingService;
import com.grimidk.formicempire.classes.entities.world.FaultLine;
import com.grimidk.formicempire.classes.entities.world.GeographicFeature;
import com.grimidk.formicempire.classes.entities.world.Hex;
import com.grimidk.formicempire.classes.infrasctructure.Savefile;
import com.grimidk.formicempire.classes.infrasctructure.World;
import com.grimidk.formicempire.classes.infrasctructure.i18n.LanguageStrings;
import com.grimidk.formicempire.classes.infrasctructure.managers.SaveManager;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameConstants;
import com.grimidk.formicempire.classes.infrasctructure.registries.GameNumbers;
import com.grimidk.formicempire.classes.infrasctructure.util.GamePaths;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class SavedMapService {

    private static final int IO_BUFFER_BYTES = 32 * 1024;
    private static final int GZIP_BUFFER_BYTES = 16 * 1024;
    private static final TypeAdapter<SavedMapData.SavedMapHex> SAVED_MAP_HEX_ADAPTER = new TypeAdapter<>() {
        @Override
        public void write(JsonWriter out, SavedMapData.SavedMapHex h) throws IOException {
            if (h == null) {
                out.nullValue();
                return;
            }
            out.beginObject();
            out.name("q").value(h.q);
            out.name("r").value(h.r);
            out.name("biomeId").value(h.biomeId);
            if (h.elevation != 0) out.name("elevation").value(h.elevation);
            if (h.hydrology != 0) out.name("hydrology").value(h.hydrology);
            if (h.timeOffset != 0) out.name("timeOffset").value(h.timeOffset);
            if (h.weatherId != 0) out.name("weatherId").value(h.weatherId);
            if (h.continentId != 0) out.name("continentId").value(h.continentId);
            if (h.island) out.name("island").value(true);
            if (h.waterDistance != 0) out.name("waterDistance").value(h.waterDistance);
            if (h.coastal) out.name("coastal").value(true);
            if (h.riverEdges != null) {
                int mask = 0;
                for (int i = 0; i < 6 && i < h.riverEdges.length; i++) {
                    if (h.riverEdges[i]) {
                        mask |= (1 << i);
                    }
                }
                if (mask != 0) {
                    out.name("rv").value(mask);
                }
            }
            if (h.nonWaterResourceSourcesGenerated != 0) {
                out.name("nonWaterResourceSourcesGenerated").value(h.nonWaterResourceSourcesGenerated);
            }
            if (h.plateId != 0) out.name("plateId").value(h.plateId);
            if (h.faultType != null) out.name("faultType").value(h.faultType);
            if (h.faultIntensity != 0) out.name("faultIntensity").value(h.faultIntensity);
            if (h.dynastySpeciesId != 0) out.name("dynastySpeciesId").value(h.dynastySpeciesId);
            if (h.dynastyId != 0) out.name("dynastyId").value(h.dynastyId);
            if (h.dynastyName != null) out.name("dynastyName").value(h.dynastyName);
            if (h.dynastyTitleKey != null) out.name("dynastyTitleKey").value(h.dynastyTitleKey);
            if (h.dynastyThemeBase != null) out.name("dynastyThemeBase").value(h.dynastyThemeBase);
            if (h.isPlayerColony) out.name("isPlayerColony").value(true);
            if (h.isCapitalColony) out.name("isCapitalColony").value(true);
            if (h.colonyName != null) out.name("colonyName").value(h.colonyName);
            out.endObject();
        }

        @Override
        public SavedMapData.SavedMapHex read(JsonReader in) throws IOException {
            if (in.peek() == JsonToken.NULL) {
                in.nextNull();
                return null;
            }
            SavedMapData.SavedMapHex h = new SavedMapData.SavedMapHex();
            in.beginObject();
            while (in.hasNext()) {
                String name = in.nextName();
                switch (name) {
                    case "q" -> h.q = in.nextInt();
                    case "r" -> h.r = in.nextInt();
                    case "biomeId" -> h.biomeId = in.nextInt();
                    case "elevation" -> h.elevation = in.nextInt();
                    case "hydrology" -> h.hydrology = in.nextInt();
                    case "timeOffset" -> h.timeOffset = in.nextInt();
                    case "weatherId" -> h.weatherId = in.nextInt();
                    case "continentId" -> h.continentId = in.nextInt();
                    case "island" -> h.island = in.nextBoolean();
                    case "waterDistance" -> h.waterDistance = in.nextInt();
                    case "coastal" -> h.coastal = in.nextBoolean();
                    case "rv" -> {
                        int mask = in.nextInt();
                        for (int i = 0; i < 6; i++) {
                            h.riverEdges[i] = (mask & (1 << i)) != 0;
                        }
                    }
                    case "riverEdges" -> {
                        in.beginArray();
                        int i = 0;
                        while (in.hasNext()) {
                            boolean val = in.nextBoolean();
                            if (i < 6) {
                                h.riverEdges[i] = val;
                            }
                            i++;
                        }
                        in.endArray();
                    }
                    case "nonWaterResourceSourcesGenerated" -> h.nonWaterResourceSourcesGenerated = in.nextInt();
                    case "plateId" -> h.plateId = in.nextInt();
                    case "faultType" -> h.faultType = nextNullableString(in);
                    case "faultIntensity" -> h.faultIntensity = in.nextInt();
                    case "dynastySpeciesId" -> h.dynastySpeciesId = in.nextInt();
                    case "dynastyId" -> h.dynastyId = in.nextInt();
                    case "dynastyName" -> h.dynastyName = nextNullableString(in);
                    case "dynastyTitleKey" -> h.dynastyTitleKey = nextNullableString(in);
                    case "dynastyThemeBase" -> h.dynastyThemeBase = nextNullableString(in);
                    case "isPlayerColony" -> h.isPlayerColony = in.nextBoolean();
                    case "isCapitalColony" -> h.isCapitalColony = in.nextBoolean();
                    case "colonyName" -> h.colonyName = nextNullableString(in);
                    default -> in.skipValue();
                }
            }
            in.endObject();
            return h;
        }
    };

    private static String nextNullableString(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        return in.nextString();
    }

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(SavedMapData.SavedMapHex.class, SAVED_MAP_HEX_ADAPTER)
            .setPrettyPrinting()
            .create();
    private static final Gson GSON_COMPACT = new GsonBuilder()
            .registerTypeAdapter(SavedMapData.SavedMapHex.class, SAVED_MAP_HEX_ADAPTER)
            .create();
    private static final int COMPACT_MAP_HEX_THRESHOLD = 10_000;
    private static final String[] BUNDLED_MAP_FILES = { "Earth.json", "Small Earth.json" };
    private static final Map<String, String> VERIFIED_BUNDLED_STAMPS = new ConcurrentHashMap<>();

    public static void ensureBundledMapsInstalled() {
        File dir = getSavedMapsDirectory();
        for (String fileName : BUNDLED_MAP_FILES) {
            File target = new File(dir, fileName);
            String targetKey = target.getAbsolutePath();
            boolean shouldCopy = !target.exists();
            if (!shouldCopy) {
                String currentStamp = target.length() + ":" + target.lastModified();
                if (currentStamp.equals(VERIFIED_BUNDLED_STAMPS.get(targetKey))) {
                    continue;
                }
                Long bundledCreatedAt = null;
                try (InputStream in = SavedMapService.class.getResourceAsStream("/maps/" + fileName)) {
                    if (in != null) {
                        bundledCreatedAt = readCreatedAtHeader(in);
                    }
                } catch (Exception ignore) {}
                if (bundledCreatedAt != null) {
                    try (InputStream in = Files.newInputStream(target.toPath())) {
                        Long existingCreatedAt = readCreatedAtHeader(in);
                        if (existingCreatedAt == null || bundledCreatedAt > existingCreatedAt) {
                            shouldCopy = true;
                        }
                    } catch (Exception e) {
                        shouldCopy = true;
                    }
                }
                if (!shouldCopy) {
                    VERIFIED_BUNDLED_STAMPS.put(targetKey, currentStamp);
                }
            }
            if (shouldCopy) {
                try (InputStream in = SavedMapService.class.getResourceAsStream("/maps/" + fileName)) {
                    if (in != null) {
                        Files.copy(in, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        VERIFIED_BUNDLED_STAMPS.put(targetKey, target.length() + ":" + target.lastModified());
                    }
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        }
    }

    private static Long readCreatedAtHeader(InputStream raw) throws IOException {
        if (raw == null) {
            return null;
        }
        try (BufferedInputStream bis = new BufferedInputStream(raw, IO_BUFFER_BYTES)) {
            if (isGzipStream(bis)) {
                try (GZIPInputStream gzis = new GZIPInputStream(bis, GZIP_BUFFER_BYTES);
                     BufferedReader br = new BufferedReader(new InputStreamReader(gzis, StandardCharsets.UTF_8), IO_BUFFER_BYTES);
                     JsonReader jr = new JsonReader(br)) {
                    return readCreatedAtFromJsonReader(jr);
                }
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(bis, StandardCharsets.UTF_8), IO_BUFFER_BYTES);
                 JsonReader jr = new JsonReader(br)) {
                return readCreatedAtFromJsonReader(jr);
            }
        }
    }

    private static Long readCreatedAtFromJsonReader(JsonReader jr) throws IOException {
        if (jr.peek() != JsonToken.BEGIN_OBJECT) {
            return null;
        }
        jr.beginObject();
        while (jr.hasNext()) {
            String name = jr.nextName();
            if ("createdAt".equals(name)) {
                return jr.nextLong();
            }
            jr.skipValue();
        }
        return null;
    }

    private static boolean isGzipStream(BufferedInputStream bis) throws IOException {
        bis.mark(2);
        int b1 = bis.read();
        int b2 = bis.read();
        bis.reset();
        return b1 == 0x1f && b2 == 0x8b;
    }

    public static File getSavedMapsDirectory() {
        File dir = new File(GamePaths.resolveSavesDirectory(), "saved_maps");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static boolean hasSavedMaps() {
        File[] files = getSavedMapFiles();
        return files != null && files.length > 0;
    }

    public static File[] getSavedMapFiles() {
        ensureBundledMapsInstalled();
        File dir = getSavedMapsDirectory();
        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".json"));
        if (files == null) {
            return new File[0];
        }
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return files;
    }

    public static boolean deleteMapFile(File file) {
        if (file != null && file.exists()) {
            return file.delete();
        }
        return false;
    }

    public static boolean clearAllSavedMaps() {
        File[] files = getSavedMapFiles();
        boolean allSuccess = true;
        for (File f : files) {
            if (f != null && f.exists()) {
                if (!f.delete()) {
                    allSuccess = false;
                }
            }
        }
        return allSuccess;
    }

    public static SavedMapData createSavedMapData(World world, String mapName) {
        return createSavedMapData(world, mapName, null);
    }

    public static SavedMapData createSavedMapData(World world, String mapName, Integer builderStage) {
        SavedMapData data = new SavedMapData();
        data.mapName = mapName;
        data.createdAt = System.currentTimeMillis();
        data.version = SaveManager.getAppVersion();
        data.builderStage = builderStage;
        data.worldWidth = world.getWorldWidth();
        data.worldHeight = world.getWorldHeight();
        data.hasIceCaps = world.hasIceCaps();
        data.iceCapPolarLimit = world.getIceCapPolarLimit();
        data.continentalLandPercentage = world.getContinentalLandPercentage();
        data.targetContinentCount = world.getTargetContinentCount();
        data.minIslandCount = world.getMinIslandCount();
        data.tectonicPlateCount = world.getTectonicPlateCount();
        data.continentCount = world.getContinentCount();
        data.islandCount = world.getIslandCount();

        if (world.getHexes() != null) {
            for (Hex h : world.getHexes()) {
                if (h == null) continue;
                SavedMapData.SavedMapHex sh = new SavedMapData.SavedMapHex();
                sh.q = h.getQ();
                sh.r = h.getR();
                sh.biomeId = (h.getBiome() != null) ? h.getBiome().getId() : 1;
                sh.elevation = h.getElevation();
                sh.hydrology = h.getHydrology();
                sh.timeOffset = h.getTimeOffset();
                sh.weatherId = (h.getLocalWeather() != null) ? h.getLocalWeather().getId() : 1;
                sh.continentId = h.getContinentId();
                sh.island = h.isIsland();
                sh.waterDistance = h.getWaterDistance();
                sh.coastal = h.isCoastal();
                sh.nonWaterResourceSourcesGenerated = h.getNonWaterResourceSourcesGenerated();
                sh.plateId = h.getPlateId();
                if (h.getFaultType() != null) {
                    sh.faultType = h.getFaultType().name();
                    sh.faultIntensity = h.getFaultIntensity();
                }
                if (h.getRiverEdges() != null) {
                    System.arraycopy(h.getRiverEdges(), 0, sh.riverEdges, 0, Math.min(6, h.getRiverEdges().length));
                }
                if (h.getColony() != null) {
                    Colony c = h.getColony();
                    sh.isPlayerColony = c.isPlayer();
                    sh.isCapitalColony = c.isCapital();
                    sh.colonyName = c.getName();
                    if (c.getDynasty() != null) {
                        Dynasty d = c.getDynasty();
                        sh.dynastyId = d.getId();
                        sh.dynastyName = d.getName();
                        sh.dynastyTitleKey = d.getTitleKey();
                        sh.dynastyThemeBase = d.getThemeBase();
                        if (d.getSpecies() != null) {
                            sh.dynastySpeciesId = d.getSpecies().getId();
                        } else {
                            sh.dynastySpeciesId = GameConstants.SPECIES_OMNI.getId();
                        }
                    } else {
                        sh.dynastySpeciesId = GameConstants.SPECIES_OMNI.getId();
                    }
                }
                data.hexes.add(sh);
            }
        }

        if (world.getGeographicFeatures() != null) {
            for (GeographicFeature gf : world.getGeographicFeatures()) {
                if (gf == null) continue;
                SavedMapData.SavedMapFeature smf = new SavedMapData.SavedMapFeature();
                smf.id = gf.getId();
                smf.type = gf.getType().name();
                smf.name = gf.getName();
                smf.nameKey = gf.getNameKey();
                for (Hex h : gf.getHexes()) {
                    if (h != null) {
                        smf.hexCoords.add(new int[]{h.getQ(), h.getR()});
                    }
                }
                data.features.add(smf);
            }
        }
        return data;
    }

    public static File saveMap(World world, String mapName) throws IOException {
        return saveMap(world, mapName, null);
    }

    public static String resolveUniqueGeneratedMapName(String baseName, File dir) {
        String raw = baseName != null ? baseName : "";
        String sanitized = raw.replaceAll("[^a-zA-Z0-9._\\- ]", "_").trim();
        if (sanitized.isEmpty()) {
            sanitized = "Generated Map";
        }
        if ("Earth".equalsIgnoreCase(sanitized) || "Small Earth".equalsIgnoreCase(sanitized)) {
            sanitized = sanitized + " Map";
        }
        String candidate = sanitized;
        if (dir != null) {
            int suffix = 2;
            while (new File(dir, candidate + ".json").exists()) {
                candidate = sanitized + " (" + suffix++ + ")";
            }
        }
        return candidate;
    }

    public static File saveGeneratedMap(World world, String baseName) throws IOException {
        ensureBundledMapsInstalled();
        String uniqueName = resolveUniqueGeneratedMapName(baseName, getSavedMapsDirectory());
        return saveMap(world, uniqueName);
    }

    public static File saveGeneratedMapData(SavedMapData data, String baseName) throws IOException {
        if (data == null) {
            return null;
        }
        ensureBundledMapsInstalled();
        String uniqueName = resolveUniqueGeneratedMapName(baseName, getSavedMapsDirectory());
        data.mapName = uniqueName;
        return writeMapToDisk(data, uniqueName);
    }

    public static File saveMap(World world, String mapName, Integer builderStage) throws IOException {
        SavedMapData data = createSavedMapData(world, mapName, builderStage);
        return writeMapToDisk(data, mapName);
    }

    private static File writeMapToDisk(SavedMapData data, String mapName) throws IOException {
        File dir = getSavedMapsDirectory();
        String safeName = mapName.replaceAll("[^a-zA-Z0-9._\\- ]", "_").trim();
        if (safeName.isEmpty()) {
            safeName = "Map_" + System.currentTimeMillis();
        }
        Gson serializer = (data.hexes != null && data.hexes.size() > COMPACT_MAP_HEX_THRESHOLD) ? GSON_COMPACT : GSON;
        File targetFile = new File(dir, safeName + ".json");
        writeCompressedMapFile(data, serializer, targetFile);
        if ("Earth".equalsIgnoreCase(safeName) || "Small Earth".equalsIgnoreCase(safeName)) {
            File resourceFile = new File("src/main/resources/maps/" + safeName + ".json");
            if (resourceFile.getParentFile() != null && resourceFile.getParentFile().isDirectory()) {
                writeCompressedMapFile(data, serializer, resourceFile);
            }
        }
        return targetFile;
    }

    public static void writeCompressedMapFile(SavedMapData data, File targetFile) throws IOException {
        Gson serializer = (data != null && data.hexes != null && data.hexes.size() > COMPACT_MAP_HEX_THRESHOLD)
                ? GSON_COMPACT
                : GSON;
        writeCompressedMapFile(data, serializer, targetFile);
    }

    private static void writeCompressedMapFile(SavedMapData data, Gson serializer, File targetFile) throws IOException {
        File tmp = new File(targetFile.getAbsolutePath() + ".tmp");
        try (GZIPOutputStream gzos = new GZIPOutputStream(Files.newOutputStream(tmp.toPath()), GZIP_BUFFER_BYTES);
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(gzos, StandardCharsets.UTF_8), IO_BUFFER_BYTES)) {
            serializer.toJson(data, writer);
            writer.flush();
        } catch (IOException e) {
            try { if (tmp.exists()) tmp.delete(); } catch (Exception ignore) {}
            throw e;
        }
        moveAtomically(tmp, targetFile);
    }

    private static void moveAtomically(File tmp, File targetFile) throws IOException {
        try {
            Files.move(tmp.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException amnse) {
            Files.move(tmp.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try { if (tmp.exists()) tmp.delete(); } catch (Exception ignore) {}
            throw e;
        }
    }

    public static SavedMapData loadMapData(File file) throws IOException {
        try (InputStream raw = Files.newInputStream(file.toPath());
             BufferedInputStream bis = new BufferedInputStream(raw, IO_BUFFER_BYTES)) {
            if (isGzipStream(bis)) {
                try (GZIPInputStream gzis = new GZIPInputStream(bis, GZIP_BUFFER_BYTES);
                     BufferedReader reader = new BufferedReader(new InputStreamReader(gzis, StandardCharsets.UTF_8), IO_BUFFER_BYTES)) {
                    return GSON.fromJson(reader, SavedMapData.class);
                }
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(bis, StandardCharsets.UTF_8), IO_BUFFER_BYTES)) {
                return GSON.fromJson(reader, SavedMapData.class);
            }
        }
    }

    public static World buildWorldFromMapData(SavedMapData data) {
        World world = new World();
        world.setWorldWidth(data.worldWidth);
        world.setWorldHeight(data.worldHeight);
        world.setHasIceCaps(data.hasIceCaps);
        world.setIceCapPolarLimit(data.iceCapPolarLimit);
        world.setContinentalLandPercentage(data.continentalLandPercentage);
        world.setTargetContinentCount(data.targetContinentCount);
        world.setMinIslandCount(data.minIslandCount);
        world.setTectonicPlateCount(data.tectonicPlateCount);

        int hexCount = data.hexes != null ? data.hexes.size() : 0;
        ArrayList<Hex> hexList = new ArrayList<>(hexCount);
        Map<String, Dynasty> restoredDynasties = new HashMap<>();
        DynastyNamingService namingService = new DynastyNamingService();
        if (data.hexes != null) {
            for (SavedMapData.SavedMapHex sh : data.hexes) {
                Hex h = new Hex();
                h.setQ(sh.q);
                h.setR(sh.r);
                h.setBiome(world.getBiomeById(sh.biomeId));
                h.setElevation(sh.elevation);
                h.setHydrology(sh.hydrology);
                int timeOffset = data.worldWidth > 0
                        ? GameNumbers.calculateTimeZoneOffset(GameNumbers.hexColumn(sh.q, sh.r), data.worldWidth)
                        : sh.timeOffset;
                h.setTimeOffset(timeOffset);
                h.setLocalWeather(world.getWeatherById(sh.weatherId));
                h.setContinentId(sh.continentId);
                h.setIsland(sh.island);
                h.setWaterDistance(sh.waterDistance);
                h.setCoastal(sh.coastal);
                h.setNonWaterResourceSourcesGenerated(sh.nonWaterResourceSourcesGenerated);
                h.setPlateId(sh.plateId);
                if (sh.faultType != null) {
                    try {
                        h.setFaultType(FaultLine.FaultType.valueOf(sh.faultType));
                        h.setFaultIntensity(sh.faultIntensity);
                    } catch (Exception ignore) {}
                }
                if (sh.riverEdges != null) {
                    for (int i = 0; i < Math.min(6, sh.riverEdges.length); i++) {
                        h.setRiverEdge(i, sh.riverEdges[i]);
                    }
                }
                if (sh.dynastySpeciesId > 0 || (sh.colonyName != null && !sh.colonyName.isEmpty())) {
                    AntSpecies species = GameConstants.getSpeciesById(sh.dynastySpeciesId);
                    if (species == null) {
                        species = GameConstants.SPECIES_OMNI;
                    }
                    String dKey = sh.dynastyId > 0
                            ? "id:" + sh.dynastyId
                            : species.getId() + ":" + sh.isPlayerColony;
                    Dynasty dyn = restoredDynasties.get(dKey);
                    if (dyn == null) {
                        int dynId = world.allocateDynastyId();
                        DynastyTitle title = (sh.dynastyTitleKey != null && !sh.dynastyTitleKey.isBlank())
                                ? GameConstants.getDynastyTitleByKey(sh.dynastyTitleKey)
                                : namingService.pickRandomTitle();
                        String themeBase = (sh.dynastyThemeBase != null && !sh.dynastyThemeBase.isBlank())
                                ? sh.dynastyThemeBase
                                : (sh.isPlayerColony ? "Player" : namingService.claimThemeKey(species));
                        namingService.registerUsedThemeKey(themeBase);
                        String dName = (sh.dynastyName != null && !sh.dynastyName.isBlank())
                                ? sh.dynastyName
                                : LanguageStrings.formatDynastyName(themeBase, title);
                        dyn = new Dynasty(dynId, dName, title.getNameKey(), sh.isPlayerColony, species);
                        dyn.setThemeBase(themeBase);
                        if (species.getDiet() != null) {
                            dyn.setStartingDiet(species.getDiet());
                        }
                        dyn.getStarterService().initializeDynasty(dyn);
                        world.registerDynasty(dyn);
                        restoredDynasties.put(dKey, dyn);
                    }
                    String colName = (sh.colonyName != null && !sh.colonyName.isEmpty()) ? sh.colonyName : dyn.getName();
                    Colony col = new Colony(world.getNextColonyId(), colName, sh.isPlayerColony);
                    col.setCapital(sh.isCapitalColony);
                    dyn.addColony(col);
                    if (sh.isCapitalColony || dyn.getCapital() == null) {
                        dyn.setCapital(col);
                    }
                    h.setColony(col);
                }
                hexList.add(h);
            }
        }
        world.setHexes(hexList);
        world.linkNeighborsFromCoordCache();
        world.classifyLandmasses();
        world.ensureFaultLinesReconstructed();

        if (data.features != null && !data.features.isEmpty()) {
            world.clearGeographicFeatures();
            for (SavedMapData.SavedMapFeature smf : data.features) {
                try {
                    GeographicFeature.FeatureType type = GeographicFeature.FeatureType.valueOf(smf.type);
                    GeographicFeature gf = new GeographicFeature(smf.id, type, smf.name, smf.nameKey);
                    if (smf.hexCoords != null) {
                        for (int[] coord : smf.hexCoords) {
                            Hex h = world.getHexAt(coord[0], coord[1]);
                            if (h != null) {
                                gf.addHex(h);
                            }
                        }
                    }
                    world.addGeographicFeature(gf);
                } catch (Exception ignore) {}
            }
        } else {
            world.ensureGeographicFeaturesReconstructed();
        }
        return world;
    }

    public static void populateSavefileFromMapData(Savefile save, SavedMapData data) {
        save.setWorldWidth(data.worldWidth);
        save.setWorldHeight(data.worldHeight);
        save.setWorldRadius(data.worldWidth / 2);
        List<Savefile.SavedHex> hexes = new ArrayList<>();
        if (data.hexes != null) {
            for (SavedMapData.SavedMapHex sh : data.hexes) {
                int timeOffset = data.worldWidth > 0
                        ? GameNumbers.calculateTimeZoneOffset(GameNumbers.hexColumn(sh.q, sh.r), data.worldWidth)
                        : sh.timeOffset;
                Savefile.SavedHex hex = new Savefile.SavedHex(sh.q, sh.r, sh.biomeId, false, timeOffset, sh.weatherId);
                hex.elevation = sh.elevation;
                hex.hydrology = sh.hydrology;
                hex.island = sh.island;
                hex.continentId = sh.continentId;
                hex.waterDistance = sh.waterDistance;
                hex.coastal = sh.coastal;
                hex.nonWaterResourceSourcesGenerated = sh.nonWaterResourceSourcesGenerated;
                hex.plateId = sh.plateId;
                hex.faultType = sh.faultType;
                hex.faultIntensity = sh.faultIntensity;
                if (sh.riverEdges != null) {
                    System.arraycopy(sh.riverEdges, 0, hex.riverEdges, 0, Math.min(6, sh.riverEdges.length));
                }
                hexes.add(hex);
            }
        }
        save.setWorldHexes(hexes);

        List<Savefile.SavedDynasty> savedDynasties = new ArrayList<>();
        List<Savefile.SavedColony> savedColonies = new ArrayList<>();
        Map<String, Savefile.SavedDynasty> dynastyByKey = new HashMap<>();
        DynastyNamingService namingService = new DynastyNamingService();
        int nextDynastyId = 1;
        int nextColonyId = 1;
        if (data.hexes != null) {
            for (SavedMapData.SavedMapHex sh : data.hexes) {
                if (sh.dynastySpeciesId <= 0 && (sh.colonyName == null || sh.colonyName.isEmpty())) {
                    continue;
                }
                AntSpecies species = GameConstants.getSpeciesById(sh.dynastySpeciesId);
                if (species == null) {
                    species = GameConstants.SPECIES_OMNI;
                }
                boolean effectivePlayer = !save.isSpectatorMode() && sh.isPlayerColony;
                String dKey = sh.dynastyId > 0
                        ? "id:" + sh.dynastyId + ":" + effectivePlayer
                        : species.getId() + ":" + effectivePlayer;
                Savefile.SavedDynasty sd = dynastyByKey.get(dKey);
                if (sd == null) {
                    sd = new Savefile.SavedDynasty();
                    sd.id = nextDynastyId++;
                    sd.speciesId = species.getId();
                    sd.startingDietId = (species.getDiet() != null) ? species.getDiet().getId() : GameConstants.DIET_FUNGIVOROUS.getId();
                    sd.isPlayer = effectivePlayer;
                    if (effectivePlayer) {
                        DynastyTitle title;
                        if (save.getPlayerDynastyTitleId() > 0) {
                            title = GameConstants.getDynastyTitleById(save.getPlayerDynastyTitleId());
                        } else if (sh.dynastyTitleKey != null && !sh.dynastyTitleKey.isBlank()) {
                            title = GameConstants.getDynastyTitleByKey(sh.dynastyTitleKey);
                        } else {
                            title = namingService.pickRandomTitle();
                        }
                        String baseName;
                        if (save.getName() != null && !save.getName().isBlank()) {
                            baseName = save.getName().trim();
                        } else if (sh.dynastyThemeBase != null && !sh.dynastyThemeBase.isBlank()) {
                            baseName = sh.dynastyThemeBase;
                        } else {
                            baseName = "Player";
                        }
                        namingService.registerUsedThemeKey(baseName);
                        sd.titleKey = title.getNameKey();
                        sd.titleId = title.getId();
                        sd.themeBase = baseName;
                        sd.name = LanguageStrings.formatDynastyName(baseName, title);
                    } else {
                        DynastyTitle title = (sh.dynastyTitleKey != null && !sh.dynastyTitleKey.isBlank())
                                ? GameConstants.getDynastyTitleByKey(sh.dynastyTitleKey)
                                : namingService.pickRandomTitle();
                        String themeBase = (sh.dynastyThemeBase != null && !sh.dynastyThemeBase.isBlank())
                                ? sh.dynastyThemeBase
                                : namingService.claimThemeKey(species);
                        namingService.registerUsedThemeKey(themeBase);
                        sd.titleKey = title.getNameKey();
                        sd.titleId = title.getId();
                        sd.themeBase = themeBase;
                        sd.name = (sh.dynastyName != null && !sh.dynastyName.isBlank()
                                && sh.dynastyTitleKey != null && !sh.dynastyTitleKey.isBlank())
                                ? sh.dynastyName
                                : LanguageStrings.formatDynastyName(themeBase, title);
                    }
                    sd.rankName = LanguageStrings.RANK_ANT;
                    Dynasty starterDyn = new Dynasty(sd.id, sd.name, sd.titleKey, effectivePlayer, species);
                    if (species.getDiet() != null) {
                        starterDyn.setStartingDiet(species.getDiet());
                    }
                    starterDyn.getStarterService().initializeDynasty(starterDyn);
                    for (Upgrade u : starterDyn.getUnlockedUpgrades()) {
                        sd.unlockedUpgradeIds.add(u.getId());
                    }
                    dynastyByKey.put(dKey, sd);
                    savedDynasties.add(sd);
                }
                Savefile.SavedColony sc = new Savefile.SavedColony();
                sc.id = nextColonyId++;
                sc.dynastyId = sd.id;
                sc.name = (sh.colonyName != null && !sh.colonyName.isEmpty()) ? sh.colonyName : sd.name;
                sc.rankName = LanguageStrings.RANK_COLONY;
                sc.isPlayer = effectivePlayer;
                sc.isCapital = sh.isCapitalColony || sd.capitalColonyId == -1;
                sc.isAutomated = !effectivePlayer;
                sc.age = sc.isCapital ? 7 : 0;
                sc.loyalty = GameNumbers.DEFAULT_COLONY_LOYALTY;
                sc.q = sh.q;
                sc.r = sh.r;
                sc.workers = 30;
                sc.queens = 1;
                sc.totalAnts = 31;
                sc.mushrooms = 50;
                sc.plants = 50;
                sc.water = 50;
                sc.protein = 25;
                if (sc.isCapital) {
                    sd.capitalColonyId = sc.id;
                }
                savedColonies.add(sc);
            }
        }
        if (!savedColonies.isEmpty()) {
            save.setDynastys(savedDynasties);
            save.setColonies(savedColonies);
        }
        if (data.features != null && !data.features.isEmpty()) {
            List<Savefile.SavedGeographicFeature> features = new ArrayList<>();
            for (SavedMapData.SavedMapFeature smf : data.features) {
                if (smf == null) continue;
                Savefile.SavedGeographicFeature sgf = new Savefile.SavedGeographicFeature();
                sgf.id = smf.id;
                sgf.type = smf.type;
                sgf.name = smf.name;
                sgf.nameKey = smf.nameKey;
                if (smf.hexCoords != null) {
                    for (int[] coord : smf.hexCoords) {
                        if (coord != null && coord.length >= 2) {
                            sgf.hexCoords.add(new int[]{coord[0], coord[1]});
                        }
                    }
                }
                features.add(sgf);
            }
            save.setGeographicFeatures(features);
        }
    }

    public static int inferLastStage(SavedMapData data, World world) {
        if (data != null && data.builderStage != null && data.builderStage >= 0 && data.builderStage <= 5) {
            return data.builderStage;
        }
        if (world != null) {
            if (world.getDynastys() != null && !world.getDynastys().isEmpty()) {
                return 5;
            }
            if (world.getHexes() != null) {
                boolean hasColony = false;
                boolean hasFeatures = (data != null && data.features != null && !data.features.isEmpty())
                        || (world.getGeographicFeatures() != null && !world.getGeographicFeatures().isEmpty());
                boolean hasLandBiome = false;
                boolean hasLandElevation = false;
                boolean hasPlatesOrFaults = false;
                for (Hex h : world.getHexes()) {
                    if (h == null) continue;
                    if (h.getColony() != null) {
                        hasColony = true;
                        break;
                    }
                    if (h.getElevation() >= 4) {
                        hasLandElevation = true;
                        if (h.getBiome() != null
                                && h.getBiome() != GameConstants.BIOME_OCEAN
                                && h.getBiome() != GameConstants.BIOME_DEEP_OCEAN
                                && h.getBiome() != GameConstants.BIOME_SHALLOW_OCEAN
                                && h.getBiome() != GameConstants.BIOME_ABYSS
                                && h.getBiome() != GameConstants.BIOME_PLAINS) {
                            hasLandBiome = true;
                        }
                    } else if (h.getBiome() != null
                            && h.getBiome() != GameConstants.BIOME_OCEAN
                            && h.getBiome() != GameConstants.BIOME_DEEP_OCEAN
                            && h.getBiome() != GameConstants.BIOME_SHALLOW_OCEAN
                            && h.getBiome() != GameConstants.BIOME_ABYSS
                            && h.getBiome() != GameConstants.BIOME_ICE_FIELD) {
                        hasLandBiome = true;
                    }
                    if (h.getPlateId() > 0 || h.getFaultType() != null) {
                        hasPlatesOrFaults = true;
                    }
                }
                if (hasColony) {
                    return 5;
                }
                if (hasFeatures) {
                    return 4;
                }
                if (hasLandBiome) {
                    return 3;
                }
                if (hasLandElevation) {
                    return 2;
                }
                if (hasPlatesOrFaults) {
                    return 1;
                }
            }
        }
        return 0;
    }
}
