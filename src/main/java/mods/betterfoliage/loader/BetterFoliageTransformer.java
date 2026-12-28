package mods.betterfoliage.loader;

import mods.octarinecore.metaprog.Reflection;
import mods.octarinecore.metaprog.Transformation;
import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;

import java.util.function.Consumer;

/**
 * Public so Forge can instantiate the coremod transformer by name.
 */
public class BetterFoliageTransformer extends Transformation.Transformer {

    public final boolean isOptifinePresent = Reflection.allAvailable(Refs.OptifineClassTransformer);

    public BetterFoliageTransformer() {
        if (FMLLaunchHandler.side().isClient()) setupClient();
    }

    public void setupClient() {
        transformMethod(Refs.showBarrierParticles, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(ctx.invokeRef(Refs.randomDisplayTick));
                if (found != null) {
                    ctx.insertAfter(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying random display tick call hook");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.varinsn(Opcodes.ALOAD, 11);
                            list.varinsn(Opcodes.ALOAD, 7);
                            list.invokeStatic(Refs.onRandomDisplayTick);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply random display tick call hook!");
                }
            }
        });

        transformMethod(Refs.getAmbientOcclusionLightValue, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(Opcodes.FRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying getAmbientOcclusionLightValue() override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.invokeStatic(Refs.getAmbientOcclusionLightValueOverride);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply getAmbientOcclusionLightValue() override!");
                }
            }
        });

        transformMethod(Refs.useNeighborBrightness, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying useNeighborBrightness() override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.invokeStatic(Refs.useNeighborBrightnessOverride);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply useNeighborBrightness() override!");
                }
            }
        });

        transformMethod(Refs.doesSideBlockRendering, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying doesSideBlockRendering() override");
                            list.varinsn(Opcodes.ALOAD, 1);
                            list.varinsn(Opcodes.ALOAD, 2);
                            list.varinsn(Opcodes.ALOAD, 3);
                            list.invokeStatic(Refs.doesSideBlockRenderingOverride);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply doesSideBlockRendering() override!");
                }
            }
        });

        transformMethod(Refs.isOpaqueCube, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying isOpaqueCube() override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.invokeStatic(Refs.isOpaqueCubeOverride);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply isOpaqueCube() override!");
                }
            }
        });

        transformMethod(Refs.setupModelRegistry, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(ctx.invokeName("addAll"));
                if (found != null) {
                    ctx.insertAfter(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying ModelLoader lifecycle callback");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.invokeStatic(Refs.onAfterLoadModelDefinitions);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply ModelLoader lifecycle callback!");
                }
            }
        });

        transformMethod(Refs.rebuildChunk, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                AbstractInsnNode renderCall = ctx.find(ctx.invokeRef(Refs.renderBlock));
                if (renderCall != null) {
                    ctx.replace(renderCall, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying RenderChunk block render override");
                            list.varinsn(Opcodes.ALOAD, isOptifinePresent ? 22 : 20);
                            list.invokeStatic(Refs.renderWorldBlock);
                        }
                    });
                }
                if (isOptifinePresent) {
                    AbstractInsnNode store = ctx.find(ctx.varinsn(Opcodes.ISTORE, 23));
                    if (store != null) {
                        ctx.insertAfter(store, new Consumer<Transformation.InstructionList>() {
                            @Override
                            public void accept(Transformation.InstructionList list) {
                                log.info("[BetterFoliageLoader] Applying RenderChunk block layer override (Optifine)");
                                list.varinsn(Opcodes.ALOAD, 19);
                                list.varinsn(Opcodes.ALOAD, 18);
                                list.varinsn(Opcodes.ALOAD, 22);
                                list.invokeStatic(Refs.canRenderBlockInLayer);
                                list.varinsn(Opcodes.ISTORE, 23);
                            }
                        });
                    }
                } else {
                    AbstractInsnNode layerCall = ctx.find(ctx.invokeRef(Refs.canRenderInLayer));
                    if (layerCall != null) {
                        ctx.replace(layerCall, new Consumer<Transformation.InstructionList>() {
                            @Override
                            public void accept(Transformation.InstructionList list) {
                                log.info("[BetterFoliageLoader] Applying RenderChunk block layer override (non-Optifine)");
                                list.invokeStatic(Refs.canRenderBlockInLayer);
                            }
                        });
                    }
                }
            }
        });

        transformMethod(Refs.embeddiumExecute, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);

                AbstractInsnNode layerCall = ctx.find(ctx.invokeRef(Refs.canRenderInLayer));
                if (layerCall != null) {
                    ctx.replace(layerCall, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying Embeddium Legacy block layer override");
                            list.invokeStatic(Refs.canRenderBlockInLayer);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply Embeddium Legacy block layer override!");
                }

                // Embeddium's execute() is matched as MCP, but its Minecraft calls stay SRG.
                AbstractInsnNode renderCall = ctx.find(ctx.invokeRef(Refs.renderBlock));
                if (renderCall == null) renderCall = ctx.find(ctx.invokeName("func_175018_a"));
                boolean appliedRender = false;
                if (renderCall != null) {
                    ctx.replace(renderCall, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying Embeddium Legacy block render override");
                            list.invokeStatic(Refs.currentRenderLayer);
                            list.invokeStatic(Refs.renderWorldBlock);
                        }
                    });
                    appliedRender = true;
                }

                AbstractInsnNode celeritasCall = ctx.find(ctx.invokeRef(Refs.celeritasRenderBlock));
                if (celeritasCall != null) {
                    ctx.replace(celeritasCall, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying Celeritas VintageBlockRenderer override");
                            list.invokeStatic(Refs.renderCeleritasBlock);
                        }
                    });
                    appliedRender = true;
                }

                if (!appliedRender) {
                    log.warn("[BetterFoliageLoader] Failed to apply Embeddium Legacy block render override!");
                }
            }
        });

        transformMethod(Refs.worldCombinedLight, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying World.getCombinedLight() round log override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.varinsn(Opcodes.ALOAD, 1);
                            list.varinsn(Opcodes.ILOAD, 2);
                            list.invokeStatic(Refs.chooseRoundLogLightBrightness);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply World.getCombinedLight() round log override!");
                }
            }
        });

        transformMethod(Refs.chunkCacheCombinedLight, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                AbstractInsnNode found = ctx.find(Opcodes.IRETURN);
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying ChunkCache.getCombinedLight() round log override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.varinsn(Opcodes.ALOAD, 1);
                            list.varinsn(Opcodes.ILOAD, 2);
                            list.invokeStatic(Refs.chooseRoundLogLightBrightness);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply ChunkCache.getCombinedLight() round log override!");
                }
            }
        });

        transformMethod(Refs.AOF_constructor, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(Transformation.MethodTransformContext ctx) {
                log.info("[BetterFoliageLoader] Setting AmbientOcclusionFace constructor public");
                ctx.makePublic();
            }
        });

        transformMethod(Refs.generateMipmapData, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                AbstractInsnNode found = ctx.find(ctx.invokeRef(Refs.blendColors));
                if (found != null) {
                    ctx.replace(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying TextureUtil mipmap generation patch (MC-114265)");
                            list.pop();
                            list.invokeStatic(Refs.mipmapAverage);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply TextureUtil mipmap generation patch!");
                }
            }
        });

        transformMethod(Refs.pooledRetain, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                log.info("[BetterFoliageLoader] Applying PooledMutableBlockPos.retain() ThreadLocal pool patch");
                ctx.replaceBody(new Consumer<Transformation.InstructionList>() {
                    @Override
                    public void accept(Transformation.InstructionList list) {
                        list.varinsn(Opcodes.ILOAD, 0);
                        list.varinsn(Opcodes.ILOAD, 1);
                        list.varinsn(Opcodes.ILOAD, 2);
                        list.invokeStatic(Refs.pooledRetainPatch);
                        list.areturn();
                    }
                });
            }
        });

        transformMethod(Refs.pooledRelease, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                ctx.applyWriterFlags(ClassWriter.COMPUTE_FRAMES, ClassWriter.COMPUTE_MAXS);
                log.info("[BetterFoliageLoader] Applying PooledMutableBlockPos.release() ThreadLocal pool patch");
                ctx.replaceBody(new Consumer<Transformation.InstructionList>() {
                    @Override
                    public void accept(Transformation.InstructionList list) {
                        list.varinsn(Opcodes.ALOAD, 0);
                        list.invokeStatic(Refs.pooledReleasePatch);
                        list.ret();
                    }
                });
            }
        });

        transformMethod(Refs.modelManagerReload, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(Opcodes.RETURN);
                boolean applied = false;
                while (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            list.invokeStatic(Refs.onAfterModelManagerReload);
                        }
                    });
                    applied = true;
                    found = ctx.find(found.getNext(), Opcodes.RETURN);
                }
                if (applied) {
                    log.info("[BetterFoliageLoader] Applying ModelManager VintageFix reload callback");
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply ModelManager VintageFix reload callback!");
                }
            }
        });

        // Nothirium already rewrites RenderChunkTaskCompile for Better Foliage.
        // Patching the same calls here races that transformer and can prevent
        // RenderChunkTaskCompile from loading.
        transformMethod(Refs.pushEntity_state, new Consumer<Transformation.MethodTransformContext>() {
            @Override
            public void accept(final Transformation.MethodTransformContext ctx) {
                AbstractInsnNode found = ctx.find(ctx.invokeRef(Refs.pushEntity_num));
                if (found != null) {
                    ctx.insertBefore(found, new Consumer<Transformation.InstructionList>() {
                        @Override
                        public void accept(Transformation.InstructionList list) {
                            log.info("[BetterFoliageLoader] Applying SVertexBuilder.pushEntity() block ID override");
                            list.varinsn(Opcodes.ALOAD, 0);
                            list.invokeStatic(Refs.getBlockIdOverride);
                        }
                    });
                } else {
                    log.warn("[BetterFoliageLoader] Failed to apply SVertexBuilder.pushEntity() block ID override!");
                }
            }
        });
    }
}
