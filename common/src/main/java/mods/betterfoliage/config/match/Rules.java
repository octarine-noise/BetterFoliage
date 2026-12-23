package mods.betterfoliage.config.match;

import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.RuleProcessingContext;
import mods.betterfoliage.util.Collections;
import mods.betterfoliage.util.Misc;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import mods.betterfoliage.mixin.BlockModelAccessor;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import static mods.betterfoliage.config.match.Match.MatchMethod.CONTAINS;
import static mods.betterfoliage.config.match.Match.MatchMethod.EXACT_MATCH;
import static mods.betterfoliage.config.match.Match.MatchMethod.EXTENDS;

public final class Rules {

    private Rules() {
    }

    public static final class MatchRules {

        private static final Match.MComparison<Class<?>, Class<?>> classExtends = Match.MComparison.of(
                EXTENDS,
                (c1, c2) -> c2.isAssignableFrom(c1)
        );

        private static final Match.MComparison<Identifier, Collections.Pair<String, String>> blockNameExact =
                Match.MComparison.of(EXACT_MATCH, MatchRules::locationMatches);

        private static final Match.MComparison<Identifier, Collections.Pair<String, String>> blockNameContains =
                Match.MComparison.of(CONTAINS, MatchRules::locationContains);

        private MatchRules() {
        }

        public static Match.MListAll visitRoot(RuleProcessingContext ctx, ParseTree.Node.MatchAll node) {
            List<Match.MAnything<Boolean>> results = new ArrayList<>();
            for (ParseTree.Node rule : node.list) {
                Match.MAnything<Boolean> result = mNode(ctx, rule);
                results.add(result);
                if (!result.getValue()) {
                    break;
                }
            }
            return new Match.MListAll(results);
        }

        public static Match.MAnything<Boolean> mNode(RuleProcessingContext ctx, ParseTree.Node node) {
            if (node instanceof ParseTree.Node.MatchValueList) {
                return mMatchList(ctx, (ParseTree.Node.MatchValueList) node);
            }
            if (node instanceof ParseTree.Node.MatchParam) {
                return mParam(ctx, (ParseTree.Node.MatchParam) node);
            }
            if (node instanceof ParseTree.Node.SetParam) {
                return mParamSet(ctx, (ParseTree.Node.SetParam) node);
            }
            if (node instanceof ParseTree.Node.Negate) {
                return mNegate(ctx, (ParseTree.Node.Negate) node);
            }
            return Match.errorAsMValue(
                    node,
                    "match type not implemented: " + Misc.quoted(node.getClass().getName())
            );
        }

        public static Match.MNegated mNegate(RuleProcessingContext ctx, ParseTree.Node.Negate node) {
            return new Match.MNegated(mNode(ctx, node.node));
        }

        public static Match.MListAny mMatchList(RuleProcessingContext ctx, ParseTree.Node.MatchValueList node) {
            List<Match.MValue<Boolean>> values = new ArrayList<>();
            for (ParseTree.Node.Value value : node.values) {
                Match.MValue<Boolean> result;
                switch (node.matchSource) {
                    case BLOCK_CLASS:
                        result = mBlockClass(ctx, node, value);
                        break;
                    case BLOCK_NAME:
                        result = mBlockName(ctx, node, value);
                        break;
                    case MODEL_LOCATION:
                        result = mModel(ctx, node, value);
                        break;
                    default:
                        throw new IllegalStateException();
                }
                values.add(result);
            }
            return new Match.MListAny(values);
        }

        public static Match.MValue<Boolean> mBlockClass(
                RuleProcessingContext ctx,
                ParseTree.Node.MatchValueList node,
                ParseTree.Node.Value value
        ) {
            Class<?> blockClassJava = ctx.discovery.blockState.getBlock().getClass();
            Match.Either.Right<Match.MValue<Boolean>, Match.MValue<Class<?>>> blockClass = Match.MValue.right(
                    blockClassJava,
                    "block class " + Misc.quoted(blockClassJava.getName()),
                    node.configSource
            );

            Match.Either<Match.MValue<Boolean>, Match.MValue<Class<?>>> target;
            if (value instanceof ParseTree.Node.Value.Literal) {
                target = Match.mapNotNull(
                        Match.asEither((ParseTree.Node.Value.Literal) value),
                        clsName -> Misc.tryDefault(null, () -> Class.forName(clsName)),
                        m -> "missing class " + m.value,
                        (m, r) -> " class " + m.value
                );
            } else if (value instanceof ParseTree.Node.Value.ClassOf) {
                target = Match.mapNotNull(
                        Match.mapValue(
                                Match.asEither((ParseTree.Node.Value.ClassOf) value),
                                Identifier::parse
                        ),
                        loc -> {
                            // The registry returns air for unknown names, which would match every block of class AirBlock
                            if (!BuiltInRegistries.BLOCK.containsKey(loc)) {
                                return null;
                            }
                            net.minecraft.world.level.block.Block block = BuiltInRegistries.BLOCK.getValue(loc);
                            return block != null ? block.getClass() : null;
                        },
                        m -> "missing block " + Misc.quoted(m.value.toString()),
                        (m, r) -> "class " + Misc.quoted(r.getName()) + " of block " + m.value
                );
            } else {
                target = Match.invalidTypeFor(value, "block class");
            }

            switch (node.matchMethod) {
                case EXACT_MATCH:
                    return Match.MComparison.equals.compare(blockClass, target);
                case EXTENDS:
                    return classExtends.compare(blockClass, target);
                case CONTAINS:
                    return Match.errorAsMValue(node, "invalid match type for block class: contains");
                default:
                    throw new IllegalStateException();
            }
        }

        public static Match.MValue<Boolean> mBlockName(
                RuleProcessingContext ctx,
                ParseTree.Node.MatchValueList node,
                ParseTree.Node.Value value
        ) {
            Match.Either<Match.MValue<Boolean>, Match.MValue<Identifier>> blockName = Match.mapNotNull(
                    Match.MValue.right(
                            ctx.discovery.blockState.getBlock(),
                            "",
                            node.configSource
                    ),
                    block -> BuiltInRegistries.BLOCK.getKey(block),
                    m -> "missing block name",
                    (m, r) -> "block name " + Misc.quoted(r.toString())
            );

            Match.Either<Match.MValue<Boolean>, Match.MValue<Collections.Pair<String, String>>> target;
            if (value instanceof ParseTree.Node.Value.Literal) {
                target = Match.map(
                        Match.asEither((ParseTree.Node.Value.Literal) value),
                        MatchRules::splitLocation,
                        MatchRules::quoteString
                );
            } else {
                target = Match.invalidTypeFor(value, "block name");
            }

            switch (node.matchMethod) {
                case EXACT_MATCH:
                    return blockNameExact.compare(blockName, target);
                case CONTAINS:
                    return blockNameContains.compare(blockName, target);
                case EXTENDS:
                    return Match.errorAsMValue(node, "invalid match type for block name: extends");
                default:
                    throw new IllegalStateException();
            }
        }

        public static Match.MValue<Boolean> mModel(
                RuleProcessingContext ctx,
                ParseTree.Node.MatchValueList node,
                ParseTree.Node.Value value
        ) {
            UnbakedModel unbaked = ctx.discovery.getUnbaked();
            Match.Either<Match.MValue<Boolean>, Match.MValue<CuboidModel>> model;
            if (unbaked instanceof CuboidModel) {
                CuboidModel blockModel = (CuboidModel) unbaked;
                model = Match.MValue.right(
                        blockModel,
                        "model " + Misc.quoted(String.valueOf(ctx.discovery.modelLocation)),
                        node.configSource
                );
            } else {
                model = Match.error(
                        node,
                        "unsupported model type: " + Misc.quoted(unbaked.getClass().getName())
                );
            }

            Match.Either<Match.MValue<Boolean>, Match.MValue<Collections.Pair<String, String>>> target;
            if (value instanceof ParseTree.Node.Value.Literal) {
                target = Match.map(
                        Match.asEither((ParseTree.Node.Value.Literal) value),
                        MatchRules::splitLocation,
                        MatchRules::quoteString
                );
            } else {
                target = Match.invalidTypeFor(value, "model");
            }

            Match.Either<Match.MValue<Boolean>, Match.MValue<List<Identifier>>> models;
            if (node.matchMethod == EXTENDS) {
                models = Match.mapValue(model, bm -> mods.betterfoliage.resource.discovery.ModelDiscovery.getAncestry(
                        ctx.discovery.bakery, ctx.discovery.modelLocation));
            } else {
                models = Match.mapValue(model, bm -> {
                    List<Identifier> single = new ArrayList<>();
                    single.add(ctx.discovery.modelLocation);
                    return single;
                });
            }

            Match.MComparison<List<Identifier>, Collections.Pair<String, String>> comparison;
            if (node.matchMethod == EXACT_MATCH || node.matchMethod == EXTENDS) {
                comparison = anyModel(node.matchMethod, MatchRules::locationMatches);
            } else {
                comparison = anyModel(CONTAINS, MatchRules::locationContains);
            }
            return comparison.compare(models, target);
        }

        public static Match.MListAny mParam(RuleProcessingContext ctx, ParseTree.Node.MatchParam node) {
            List<Match.MValue<Boolean>> results = new ArrayList<>();
            for (ParseTree.Node.Value value : node.values) {
                Match.Either<Match.MValue<Boolean>, Match.MValue<String>> paramValue;
                String existing = ctx.params.get(node.name);
                if (existing != null) {
                    paramValue = Match.MValue.right(
                            existing,
                            "parameter " + Misc.quoted(node.name),
                            node.configSource,
                            false
                    );
                } else {
                    paramValue = Match.error(node, "missing parameter " + Misc.quoted(node.name));
                }

                Match.Either<Match.MValue<Boolean>, Match.MValue<String>> target;
                if (value instanceof ParseTree.Node.Value.Literal) {
                    target = Match.mapDescription(
                            Match.asEither((ParseTree.Node.Value.Literal) value),
                            m -> Misc.quoted(m.description)
                    );
                } else {
                    target = Match.invalidTypeFor(value, "parameter");
                }
                results.add(Match.MComparison.equals.compare(paramValue, target));
            }
            return new Match.MListAny(results);
        }

        public static Match.MValue<Boolean> mParamSet(RuleProcessingContext ctx, ParseTree.Node.SetParam node) {
            Match.Either<Match.MValue<Boolean>, Match.MValue<String>> target;
            ParseTree.Node.Value nodeValue = node.value;
            if (nodeValue instanceof ParseTree.Node.Value.Literal) {
                target = Match.asEither((ParseTree.Node.Value.Literal) nodeValue);
            } else if (nodeValue instanceof ParseTree.Node.Value.Texture) {
                UnbakedModel modelRaw = ctx.discovery.getUnbaked();
                if (modelRaw instanceof CuboidModel) {
                    CuboidModel model = (CuboidModel) modelRaw;
                    target = Match.map(
                            Match.asEither((ParseTree.Node.Value.Texture) nodeValue),
                            spriteName -> textureOf(ctx, spriteName),
                            (m, r) -> "texture \"" + m.value + "\" = \"" + r + "\" of model " + ctx.discovery.modelLocation
                    );
                } else {
                    target = Match.error(
                            node,
                            "unsupported model type: " + Misc.quoted(modelRaw.getClass().getName())
                    );
                }
            } else if (nodeValue instanceof ParseTree.Node.Value.Tint) {
                UnbakedModel modelRaw = ctx.discovery.getUnbaked();
                if (modelRaw instanceof CuboidModel) {
                    CuboidModel model = (CuboidModel) modelRaw;
                    target = Match.toRight(
                            Match.mapNotNull(
                                    Match.asEither((ParseTree.Node.Value.Tint) nodeValue),
                                    spriteName -> {
                                        Integer tint = tintOf(ctx, model, spriteName);
                                        return tint != null ? tint.toString() : null;
                                    },
                                    m -> "tint index -1 for unused sprite " + m.value,
                                    (m, r) -> "tint index " + r + " for sprite " + m.value
                            ),
                            "-1"
                    );
                } else {
                    target = Match.error(
                            node,
                            "unsupported model type: " + Misc.quoted(modelRaw.getClass().getName())
                    );
                }
            } else {
                target = Match.invalidTypeFor(nodeValue, "prameter");
            }

            target.ifRight(m -> ctx.params.put(node.name, m.value));
            return Match.flattenMEither(
                    Match.mapValue(
                            Match.mapDescription(
                                    target,
                                    m -> "parameter " + node.name + " set to " + m.value
                            ),
                            v -> true
                    )
            );
        }

        private static Match.MComparison<List<Identifier>, Collections.Pair<String, String>> anyModel(
                Match.MatchMethod matchMethod,
                java.util.function.BiFunction<Identifier, Collections.Pair<String, String>, Boolean> func
        ) {
            return Match.MComparison.of(matchMethod, (models, partial) -> {
                for (Identifier loc : models) {
                    if (func.apply(loc, partial)) {
                        return true;
                    }
                }
                return false;
            });
        }

        public static boolean locationMatches(Identifier loc, Collections.Pair<String, String> partial) {
            return (partial.first == null || loc.getNamespace().equals(partial.first))
                    && loc.getPath().equals(partial.second);
        }

        public static boolean locationContains(Identifier loc, Collections.Pair<String, String> partial) {
            return (partial.first == null || loc.getNamespace().contains(partial.first))
                    && loc.getPath().contains(partial.second);
        }

        public static Collections.Pair<String, String> splitLocation(String str) {
            if (str.contains(":")) {
                Identifier loc = Identifier.parse(str);
                return Collections.Pair.of(loc.getNamespace(), loc.getPath());
            }
            return Collections.Pair.of(null, str);
        }

        public static <T, R> String quoteString(Match.MValue<T> mValue, R newValue) {
            return Misc.quoted(mValue.description);
        }

        private static String textureOf(RuleProcessingContext ctx, String spriteName) {
            if (ctx.discovery.getResolved() == null) {
                return "";
            }
            var material = ctx.discovery.getResolved().getTopTextureSlots().getMaterial(spriteName);
            return material != null ? material.sprite().toString() : "";
        }

        public static Integer tintOf(RuleProcessingContext ctx, CuboidModel model, String spriteName) {
            net.minecraft.client.resources.model.ResolvedModel resolved = ctx.discovery.getResolved();
            while (resolved != null) {
                if (resolved.getTopGeometry() instanceof net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry geometry) {
                    Integer tint = Collections.findFirst(geometry.elements(), element -> Collections.findFirst(
                            element.faces().entrySet(),
                            entry -> {
                                CuboidFace face = entry.getValue();
                                if (("#" + spriteName).equals(face.texture())) {
                                    return face.tintIndex();
                                }
                                return null;
                            }
                    ));
                    if (tint != null) {
                        return tint;
                    }
                }
                resolved = resolved.parent();
            }
            return null;
        }
    }
}