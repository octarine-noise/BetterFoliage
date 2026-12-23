package mods.betterfoliage.resource.discovery;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.config.match.Match;
import mods.betterfoliage.config.match.ParseTree;
import mods.betterfoliage.config.match.Rules;
import mods.betterfoliage.util.Misc;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.MultiVariant;
import net.minecraft.resources.ResourceLocation;
import org.apache.logging.log4j.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class RuleBasedDiscovery extends ModelDiscovery.AbstractModelDiscovery {
    public final Map<String, ParametrizedModelDiscovery> discoverers = new HashMap<>();

    @Override
    public void processModel(BakingLifecycle.ModelDiscoveryContext ctx) {
        net.minecraft.client.resources.model.UnbakedModel unbaked = ctx.getUnbaked();
        if (unbaked instanceof MultiVariant) {
            processContainerModel(ctx);
        } else if (unbaked instanceof BlockModel) {
            processBlockModel(ctx);
        }
    }

    public void processBlockModel(BakingLifecycle.ModelDiscoveryContext ctx) {
        RuleProcessingContext ruleCtx = new RuleProcessingContext(ctx);
        List<ParseTree.Node.MatchAll> rulesToCheck = new ArrayList<>(BetterFoliage.blockConfig.rules);
        List<Match.MListAll> ruleResults = new ArrayList<>();
        int previousSize = 0;

        while (rulesToCheck.size() != previousSize) {
            previousSize = rulesToCheck.size();
            Iterator<ParseTree.Node.MatchAll> iterator = rulesToCheck.listIterator();
            while (iterator.hasNext()) {
                ParseTree.Node.MatchAll rule = iterator.next();
                Match.MListAll result = Rules.MatchRules.visitRoot(ruleCtx, rule);
                ruleResults.add(result);
                if (result.getValue() || result.isImmutable()) {
                    iterator.remove();
                }
            }
        }

        if (ruleResults.stream().anyMatch(r -> r.getValue())) {
            detailLogger.log(Level.INFO, "================================");
            detailLogger.log(Level.INFO, "block state: " + ctx.blockState);
            detailLogger.log(Level.INFO, "block class: " + ctx.blockState.getBlock().getClass().getName());
            detailLogger.log(Level.INFO, "model      : " + ctx.modelLocation);
            detailLogger.log(Level.INFO, "--------------------------------");
            for (Match.MListAll match : ruleResults) {
                logResult(match);
            }
        }

        ParametrizedModelDiscovery discovery = discoverers.get(ruleCtx.params.get("type"));
        if (discovery != null) {
            discovery.processModel(ctx, ruleCtx.params);
        }
    }

    public void logResult(Match.MAnything<Boolean> match) {
        if (match instanceof Match.MListAll) {
            Match.MListAll listAll = (Match.MListAll) match;
            if (listAll.list.stream().anyMatch(item -> item.getValue())) {
                boolean seenInvariantSuccess = false;
                for (Match.MAnything<Boolean> item : listAll.list) {
                    if (item.isImmutable() && item.getValue()) {
                        seenInvariantSuccess = true;
                    }
                    if (seenInvariantSuccess) {
                        logResult(item);
                    }
                }
            }
        } else if (match instanceof Match.MListAny) {
            Match.MListAny listAny = (Match.MListAny) match;
            if (listAny.getValue()) {
                for (Match.MAnything<Boolean> item : listAny.list) {
                    if (item.getValue()) {
                        logResult(item);
                        break;
                    }
                }
            } else {
                for (Match.MAnything<Boolean> item : listAny.list) {
                    logResult(item);
                }
            }
        } else if (match instanceof Match.MNegated) {
            logResult(((Match.MNegated) match).inner);
        } else if (match instanceof Match.MValue) {
            Match.MValue<Boolean> value = (Match.MValue<Boolean>) match;
            detailLogger.log(Level.INFO, "[" + value.configSource + "] " + value.description);
        }
    }

    public static class RuleProcessingContext {
        public final BakingLifecycle.ModelDiscoveryContext discovery;
        public final Map<String, String> params = new HashMap<>();

        public RuleProcessingContext(BakingLifecycle.ModelDiscoveryContext discovery) {
            this.discovery = discovery;
            params.put("type", "none");
        }
    }

    public abstract static class ParametrizedModelDiscovery extends Misc.HasLogger {
        public abstract void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params);

        protected ResourceLocation location(Map<String, String> map, String key) {
            String raw = map.get(key);
            ResourceLocation result = raw != null ? ResourceLocation.parse(raw) : null;
            if (result == null) {
                detailLogger.log(Level.WARN, "Cannot find texture parameter \"" + key + "\"");
            }
            return result;
        }

        protected Integer getInt(Map<String, String> map, String key) {
            String raw = map.get(key);
            Integer result = raw != null ? Integer.valueOf(raw) : null;
            if (result == null) {
                detailLogger.log(Level.WARN, "Cannot find integer parameter \"" + key + "\"");
            }
            return result;
        }
    }
}