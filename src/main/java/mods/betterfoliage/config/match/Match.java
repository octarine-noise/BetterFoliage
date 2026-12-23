package mods.betterfoliage.config.match;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class Match {

    private Match() {
    }

    public enum MatchMethod {
        EXACT_MATCH,
        EXTENDS,
        CONTAINS;

        public String description(boolean isSuccess) {
            switch (this) {
                case EXACT_MATCH:
                    return isSuccess ? "matches" : "does not match";
                case EXTENDS:
                    return isSuccess ? "extends" : "does not extend";
                case CONTAINS:
                    return isSuccess ? "contains" : "does not contain";
                default:
                    throw new IllegalStateException();
            }
        }
    }

    public static abstract class Either<L, R> {
        public static class Left<L, R> extends Either<L, R> {
            public final L left;

            public Left(L left) {
                this.left = left;
            }
        }

        public static class Right<L, R> extends Either<L, R> {
            public final R right;

            public Right(R right) {
                this.right = right;
            }
        }

        public L leftOrNull() {
            if (this instanceof Left) {
                return ((Left<L, R>) this).left;
            }
            return null;
        }

        public R rightOrNull() {
            if (this instanceof Right) {
                return ((Right<L, R>) this).right;
            }
            return null;
        }

        public <R2> Either<L, R2> map(Function<R, R2> func) {
            if (this instanceof Left) {
                return (Either<L, R2>) this;
            }
            Right<L, R> right = (Right<L, R>) this;
            return new Right<>(func.apply(right.right));
        }

        public <L2> Either<L2, R> mapLeft(Function<L, L2> func) {
            if (this instanceof Left) {
                Left<L, R> left = (Left<L, R>) this;
                return new Left<>(func.apply(left.left));
            }
            return (Either<L2, R>) this;
        }

        public void ifRight(java.util.function.Consumer<R> action) {
            if (this instanceof Right) {
                action.accept(((Right<L, R>) this).right);
            }
        }

        public static <L, R> Left<L, R> ofLeft(L left) {
            return new Left<>(left);
        }

        public static <L, R> Right<L, R> ofRight(R right) {
            return new Right<>(right);
        }
    }

    public static <L, R, R2> Either<L, R2> flatMap(Either<L, R> either, Function<R, Either<L, R2>> func) {
        if (either instanceof Either.Left) {
            return (Either<L, R2>) either;
        }
        return func.apply(((Either.Right<L, R>) either).right);
    }

    public static <L, R, L2> Either<L2, R> flatMapLeft(Either<L, R> either, Function<L, Either<L2, R>> func) {
        if (either instanceof Either.Left) {
            return func.apply(((Either.Left<L, R>) either).left);
        }
        return (Either<L2, R>) either;
    }

    public static <T> T flatten(Either<T, T> either) {
        if (either instanceof Either.Left) {
            return ((Either.Left<T, T>) either).left;
        }
        return ((Either.Right<T, T>) either).right;
    }

    public interface MAnything<T> {
        T getValue();

        boolean isImmutable();
    }

    public static class MListAll implements MAnything<Boolean> {
        public final List<MAnything<Boolean>> list;

        public MListAll(List<MAnything<Boolean>> list) {
            this.list = list;
        }

        @Override
        public Boolean getValue() {
            for (MAnything<Boolean> item : list) {
                if (!item.getValue()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean isImmutable() {
            for (MAnything<Boolean> item : list) {
                if (!item.isImmutable()) {
                    return false;
                }
            }
            return true;
        }
    }

    public static class MListAny implements MAnything<Boolean> {
        public final List<MValue<Boolean>> list;

        public MListAny(List<MValue<Boolean>> list) {
            this.list = list;
        }

        @Override
        public Boolean getValue() {
            for (MValue<Boolean> item : list) {
                if (item.getValue()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean isImmutable() {
            for (MValue<Boolean> item : list) {
                if (!item.isImmutable()) {
                    return false;
                }
            }
            return true;
        }
    }

    public static class MNegated implements MAnything<Boolean> {
        public final MAnything<Boolean> inner;

        public MNegated(MAnything<Boolean> inner) {
            this.inner = inner;
        }

        @Override
        public Boolean getValue() {
            return !inner.getValue();
        }

        @Override
        public boolean isImmutable() {
            return inner.isImmutable();
        }
    }

    public static class MValue<T> implements MAnything<T> {
        public final T value;
        public final String description;
        public final ParseTree.ConfigSource configSource;
        public final boolean immutable;

        public MValue(T value, String description, ParseTree.ConfigSource configSource, boolean immutable) {
            this.value = value;
            this.description = description;
            this.configSource = configSource;
            this.immutable = immutable;
        }

        @Override
        public T getValue() {
            return value;
        }

        @Override
        public boolean isImmutable() {
            return immutable;
        }

        public static <T> Either.Right<MValue<Boolean>, MValue<T>> right(
                T value,
                String description,
                ParseTree.ConfigSource configSource,
                boolean immutable
        ) {
            return Either.ofRight(new MValue<>(value, description, configSource, immutable));
        }

        public static <T> Either.Right<MValue<Boolean>, MValue<T>> right(
                T value,
                String description,
                ParseTree.ConfigSource configSource
        ) {
            return right(value, description, configSource, true);
        }

        public static <T> Either.Left<MValue<Boolean>, MValue<T>> left(
                String description,
                ParseTree.ConfigSource configSource,
                boolean immutable
        ) {
            return Either.ofLeft(new MValue<>(false, description, configSource, immutable));
        }

        public static <T> Either.Left<MValue<Boolean>, MValue<T>> left(
                String description,
                ParseTree.ConfigSource configSource
        ) {
            return MValue.<T>left(description, configSource, true);
        }
    }

    public static Either.Right<MValue<Boolean>, MValue<String>> asEither(ParseTree.Node.Value valueNode) {
        return MValue.right(valueNode.value, valueNode.value, valueNode.configSource, true);
    }

    public static <T> Either.Left<MValue<Boolean>, MValue<T>> valueLeft(
            ParseTree.Node.Value valueNode,
            String description
    ) {
        return MValue.left(description, valueNode.configSource);
    }

    public static <T> Either.Left<MValue<Boolean>, MValue<T>> invalidTypeFor(ParseTree.Node node, String type) {
        return MValue.left(
                "invalid type for " + type + ": [" + node.getClass().getName() + "]",
                node.getConfigSource()
        );
    }

    public static <T> Either.Left<MValue<Boolean>, MValue<T>> error(ParseTree.Node node, String description) {
        return MValue.left(description, node.getConfigSource());
    }

    public static MValue<Boolean> errorAsMValue(ParseTree.Node node, String description) {
        return Match.<Boolean>error(node, description).left;
    }

    public static <T, R> Either<MValue<Boolean>, MValue<R>> mapValue(
            Either<MValue<Boolean>, MValue<T>> either,
            Function<T, R> func
    ) {
        return either.map(m -> new MValue<>(
                func.apply(m.value),
                m.description,
                m.configSource,
                m.immutable
        ));
    }

    public static <T> Either<MValue<Boolean>, MValue<T>> mapDescription(
            Either<MValue<Boolean>, MValue<T>> either,
            Function<MValue<T>, String> func
    ) {
        return either.map(m -> new MValue<>(
                m.value,
                func.apply(m),
                m.configSource,
                m.immutable
        ));
    }

    public static <T, R> Either<MValue<Boolean>, MValue<R>> map(
            Either<MValue<Boolean>, MValue<T>> either,
            Function<T, R> func,
            java.util.function.BiFunction<MValue<T>, R, String> description
    ) {
        return either.map(t -> {
            R r = func.apply(t.value);
            return new MValue<>(r, description.apply(t, r), t.configSource, t.immutable);
        });
    }

    public static <T, R> Either<MValue<Boolean>, MValue<R>> mapNotNull(
            Either<MValue<Boolean>, MValue<T>> either,
            Function<T, R> func,
            Function<MValue<T>, String> dLeft,
            java.util.function.BiFunction<MValue<T>, R, String> dRight
    ) {
        return flatMap(either, t -> {
            R result = func.apply(t.value);
            if (result != null) {
                return MValue.right(result, dRight.apply(t, result), t.configSource, t.immutable);
            }
            return MValue.left(dLeft.apply(t), t.configSource, t.immutable);
        });
    }

    public static <T, R> Either<MValue<Boolean>, MValue<R>> mapNotNull(
            Either<MValue<Boolean>, MValue<T>> either,
            Function<T, R> func
    ) {
        return mapNotNull(either, func, m -> m.description, (m, r) -> m.description);
    }

    public static <T> Either<MValue<Boolean>, MValue<T>> toRight(
            Either<MValue<Boolean>, MValue<T>> either,
            T value
    ) {
        return flatMapLeft(either, left -> MValue.right(value, left.description, left.configSource, left.immutable));
    }

    public static MValue<Boolean> flattenMEither(Either<MValue<Boolean>, MValue<Boolean>> either) {
        return flatten(either);
    }

    public static class MComparison<T1, T2> {
        private final String opTrue;
        private final String opFalse;
        public final java.util.function.BiFunction<T1, T2, Boolean> testFunc;

        public MComparison(String opTrue, String opFalse, java.util.function.BiFunction<T1, T2, Boolean> testFunc) {
            this.opTrue = opTrue;
            this.opFalse = opFalse;
            this.testFunc = testFunc;
        }

        public MValue<Boolean> compare(
                Either<MValue<Boolean>, ? extends MValue<? extends T1>> value1,
                Either<MValue<Boolean>, ? extends MValue<? extends T2>> value2
        ) {
            if (value1 instanceof Either.Left) {
                return value1.leftOrNull();
            }
            if (value2 instanceof Either.Left) {
                return value2.leftOrNull();
            }
            MValue<? extends T1> v1 = value1.rightOrNull();
            MValue<? extends T2> v2 = value2.rightOrNull();
            boolean isSuccess = testFunc.apply(v1.value, v2.value);
            return new MValue<>(
                    isSuccess,
                    v1.description + " " + (isSuccess ? opTrue : opFalse) + " " + v2.description,
                    v2.configSource,
                    v1.immutable && v2.immutable
            );
        }

        public static <T1, T2> MComparison<T1, T2> of(MatchMethod matchMethod, java.util.function.BiFunction<T1, T2, Boolean> testFunc) {
            return new MComparison<>(matchMethod.description(true), matchMethod.description(false), testFunc);
        }

        public static final MComparison<Object, Object> equals = of(
                MatchMethod.EXACT_MATCH,
                (t1, t2) -> Objects.equals(t1, t2)
        );
    }
}