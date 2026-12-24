package optifine;

import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraft.launchwrapper.ITweaker;
import net.minecraft.launchwrapper.LaunchClassLoader;

import java.io.File;
import java.util.List;

public class OptifineTweakerDevWrapper implements ITweaker {
    @Override
    public void acceptOptions(List<String> args, File gameDir, File assetsDir, String profile) {
    }

    @Override
    public String[] getLaunchArguments() {
        return new String[0];
    }

    @Override
    public String getLaunchTarget() {
        return "net.minecraft.client.main.Main";
    }

    @Override
    public void injectIntoClassLoader(LaunchClassLoader classLoader) {
        classLoader.registerTransformer("optifine.OptifineTweakerDevWrapper$OptifineTransformerDevWrapper");
    }

    public static class OptifineTransformerDevWrapper implements IClassTransformer {

        public final IClassTransformer ofTransformer;

        public OptifineTransformerDevWrapper() {
            try {
                ofTransformer = (IClassTransformer) Class.forName("optifine.OptiFineClassTransformer").newInstance();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        @Override
        public byte[] transform(String name, String transformedName, byte[] classData) {
            return ofTransformer.transform(name == null ? null : name.replace(".", "/"), transformedName, classData);
        }
    }
}
