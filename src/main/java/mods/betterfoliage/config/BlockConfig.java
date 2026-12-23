package mods.betterfoliage.config;

import mods.betterfoliage.config.match.ParseTree;
import mods.betterfoliage.config.match.parser.BlockConfigParser;
import mods.betterfoliage.config.match.parser.ParseException;
import mods.betterfoliage.config.match.parser.TokenMgrError;
import mods.betterfoliage.util.Misc;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BlockConfig extends Misc.HasLogger {

    public List<ParseTree.Node.MatchAll> rules;

    public BlockConfig() {
        this.rules = new ArrayList<>();
    }

    public void readConfig(ResourceManager manager) {
        List<ParseTree.Node.MatchAll> collected = new ArrayList<>();
        for (ResourceLocation configLocation : manager.listResources("config/betterfoliage", path -> path.endsWith(".rules"))) {
            try {
                BlockConfigParser parser = new BlockConfigParser(manager.getResource(configLocation).getInputStream());
                parser.configFile = Misc.stripStart(configLocation, "config/betterfoliage/").toString();
                collected.addAll(parser.matchFile());
            } catch (ParseException e) {
                collected.addAll(parseError(e, configLocation));
            } catch (TokenMgrError e) {
                collected.addAll(parseError(e, configLocation));
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        }
        this.rules = collected;
    }

    public List<ParseTree.Node.MatchAll> parseError(Throwable e, ResourceLocation location) {
        String message = "Error parsing block config " + location + ": " + e.getMessage();
        logger.log(Level.ERROR, message);
        detailLogger.log(Level.ERROR, message);
        return Collections.emptyList();
    }
}