package com.flexiwms.platform.infrastructure.metrics.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

/**
 * The type Units.
 */
public class Units {

    /**
     * The enum Default.
     */
    public enum Default implements Unit {

        /**
         * Not set default.
         */
        NOT_SET;

        @JsonCreator
        public static Default parseId(String id) {
            return Unit.parseId(Default.class, id);
        }
    }

    /**
     * The enum Time unit.
     */
    public enum TimeUnit implements Unit {

        /**
         * Nanoseconds time unit.
         */
        NANOSECONDS,

        /**
         * Microseconds time unit.
         */
        MICROSECONDS,

        /**
         * Milliseconds time unit.
         */
        MILLISECONDS,

        /**
         * Seconds time unit.
         */
        SECONDS,

        /**
         * Minutes time unit.
         */
        MINUTES,

        /**
         * Hours time unit.
         */
        HOURS,

        /**
         * Days time unit.
         */
        DAYS;

        @JsonCreator
        public static TimeUnit parseId(String id) {
            return Unit.parseId(TimeUnit.class, id);
        }
    }

    /**
     * The enum Data unit.
     */
    public enum DataUnit implements Unit {

        /**
         * Bit data unit.
         */
        BIT,

        /**
         * Bytes data unit.
         */
        BYTES,

        /**
         * Kilobytes data unit.
         */
        KILOBYTES,

        /**
         * Megabytes data unit.
         */
        MEGABYTES,

        /**
         * Gigabytes data unit.
         */
        GIGABYTES;

        @JsonCreator
        public static DataUnit parseId(String id) {
            return Unit.parseId(DataUnit.class, id);
        }
    }

    /**
     * The interface Unit.
     */
    @JsonTypeInfo(
            use = JsonTypeInfo.Id.NAME,
            property = "type"
    )
    @JsonSubTypes({
            @JsonSubTypes.Type(value = Default.class, name = "DEFAULT"),
            @JsonSubTypes.Type(value = TimeUnit.class, name = "TIMEUNIT"),
            @JsonSubTypes.Type(value = DataUnit.class, name = "DATAUNIT"),
    })
    public interface Unit {

        /**
         * Name string.
         *
         * @return the string
         */
        String name();

        default String getId() {
            return name().toLowerCase();
        }

        static <T extends Enum<?> & Unit> T parseId(Class<T> cls, String id) {
            T res = parseId(cls.getEnumConstants(), id, null);

            if (res != null) {
                return res;
            }

            throw new EnumConstantNotPresentException(cls, id);
        }

        static <T extends Unit> T parseId(T[] values, String id, T def) {
            for (T value : values) {
                if (id != null ? id.equalsIgnoreCase(value.getId()) : value.getId() == null) {
                    return value;
                }
            }
            return def;
        }

        static <T extends Unit> T get(T value, T def) {
            return value != null ? value : def;
        }
    }
}

