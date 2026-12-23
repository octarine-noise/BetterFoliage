package mods.betterfoliage.config.match;

import mods.betterfoliage.config.match.Match.MatchMethod;

import java.util.List;
import java.util.Objects;

public final class ParseTree {

    private ParseTree() {
    }

    public static class ConfigSource {
        public final String configFile;
        public final int line;
        public final int column;

        public ConfigSource(String configFile, int line, int column) {
            this.configFile = configFile;
            this.line = line;
            this.column = column;
        }

        @Override
        public String toString() {
            return configFile + " @ R" + line + ",C" + column;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof ConfigSource)) {
                return false;
            }
            ConfigSource that = (ConfigSource) o;
            return line == that.line
                    && column == that.column
                    && Objects.equals(configFile, that.configFile);
        }

        @Override
        public int hashCode() {
            return Objects.hash(configFile, line, column);
        }

        public ConfigSource copy() {
            return copy(configFile, line, column);
        }

        public ConfigSource copy(String configFile, int line, int column) {
            return new ConfigSource(configFile, line, column);
        }
    }

    public static abstract class Node {
        public abstract ConfigSource getConfigSource();

        public enum MatchSource {
            BLOCK_CLASS,
            BLOCK_NAME,
            MODEL_LOCATION
        }

        public static class MatchValueList extends Node {
            public final MatchSource matchSource;
            public final MatchMethod matchMethod;
            public final ConfigSource configSource;
            public final List<Value> values;

            public MatchValueList(
                    MatchSource matchSource,
                    MatchMethod matchMethod,
                    ConfigSource configSource,
                    List<Value> values
            ) {
                this.matchSource = matchSource;
                this.matchMethod = matchMethod;
                this.configSource = configSource;
                this.values = values;
            }

            @Override
            public ConfigSource getConfigSource() {
                return configSource;
            }
        }

        public static class MatchParam extends Node {
            public final String name;
            public final List<Value> values;
            public final ConfigSource configSource;

            public MatchParam(String name, List<Value> values, ConfigSource configSource) {
                this.name = name;
                this.values = values;
                this.configSource = configSource;
            }

            @Override
            public ConfigSource getConfigSource() {
                return configSource;
            }
        }

        public static class Negate extends Node {
            public final Node node;

            public Negate(Node node) {
                this.node = node;
            }

            @Override
            public ConfigSource getConfigSource() {
                return node.getConfigSource();
            }
        }

        public static class SetParam extends Node {
            public final String name;
            public final Value value;
            public final ConfigSource configSource;

            public SetParam(String name, Value value, ConfigSource configSource) {
                this.name = name;
                this.value = value;
                this.configSource = configSource;
            }

            @Override
            public ConfigSource getConfigSource() {
                return configSource;
            }
        }

        public static class MatchAll extends Node {
            public final ConfigSource configSource;
            public final List<Node> list;

            public MatchAll(ConfigSource configSource, List<Node> list) {
                this.configSource = configSource;
                this.list = list;
            }

            @Override
            public ConfigSource getConfigSource() {
                return configSource;
            }
        }

        public static abstract class Value extends Node {
            public final ConfigSource configSource;
            public final String value;

            public Value(ConfigSource configSource, String value) {
                this.configSource = configSource;
                this.value = value;
            }

            @Override
            public ConfigSource getConfigSource() {
                return configSource;
            }

            public static class Literal extends Value {
                public Literal(ConfigSource configSource, String value) {
                    super(configSource, value);
                }
            }

            public static class ClassOf extends Value {
                public ClassOf(ConfigSource configSource, String value) {
                    super(configSource, value);
                }
            }

            public static class Texture extends Value {
                public Texture(ConfigSource configSource, String value) {
                    super(configSource, value);
                }
            }

            public static class Tint extends Value {
                public Tint(ConfigSource configSource, String value) {
                    super(configSource, value);
                }
            }
        }
    }
}