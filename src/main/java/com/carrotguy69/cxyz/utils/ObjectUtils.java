package com.carrotguy69.cxyz.utils;

import com.carrotguy69.cxyz.CXYZ;
import com.google.common.collect.Multimap;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Collection;
import java.util.Objects;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.HashMap;

import java.util.Random;
import java.util.stream.Collectors;

public class ObjectUtils {

    public static boolean parseBoolean(String s) {
        // "false", "0" -> false; all else true

        return s != null && !s.equalsIgnoreCase("0") && !s.equalsIgnoreCase("false");
    }

    public static boolean parseBoolean(int i) {
        return i != 0;
    }

    public static boolean parseCasualBoolean(String s) {
        return !List.of("no", "disable", "off", "false", "0").contains(s.toLowerCase());
    }

    public static boolean parseCasualBoolean(String s, boolean def) {

        if (s == null)
            return def;

        return !List.of("no", "disable", "off", "false", "0").contains(s.toLowerCase());
    }

    public static List<String> getCasualBooleanOptions() {
        return List.of("yes", "no", "enable", "disable", "on", "off", "true", "false", "1", "0");
    }

    public static boolean containsIgnoreCase(Collection<String> collection, String sequence) {
        for (String s : collection) {
            if (s.toLowerCase().contains(sequence.toLowerCase())) {
                return true;
            }
        }

        return false;
    }

    public static boolean equalsIgnoreCaseNullSafe(String a, String b) {
        if (a == null && b == null)
            return true;

        if (a == null) {
            return false;
        }

        if (b == null) {
            return false;
        }

        return a.equalsIgnoreCase(b);
    }

    public static int occurrencesOf(String string, String sequence) {
        return string.length() - string.replace(sequence, "").length() / sequence.length();
    }

    public static String[] slice(String[] array, int start, int end) {
        return Arrays.copyOfRange(array, Math.max(0, Math.min(start, array.length)), Math.max(0, Math.min(end, array.length)));
    }

    public static String[] slice(String[] array, int start) {
        return Arrays.copyOfRange(array, Math.max(0, Math.min(start, array.length)), array.length);
    }

    public static String sliceToString(String[] array, int start) {
        String[] new_array = Arrays.copyOfRange(array, Math.max(0, Math.min(start, array.length)), array.length);
        return String.join(" ", new_array);
    }

    public static String[] removeItem(String[] array, String item) {
        ArrayList<String> list = new ArrayList<>(Arrays.asList(array));

        String toRemove = null;

        for (String s : list) {
            if (s.equalsIgnoreCase(item)) {
                toRemove = s;
                break;
            }
        }

        if (toRemove == null) {
            return list.toArray(array);
        }

        list.remove(toRemove);
        array = new String[list.size()];

        return list.toArray(array);
    }

    public static <K, V> boolean removeFromMultimap(Multimap<K, V> map, K key, V value) {
        if (!map.containsKey(key))
            return false;

        if (!map.containsValue(value))
            return false;

        Collection<V> collection = map.get(key);

        for (V v : collection) {
            if (Objects.equals(value, v)) {
                // Remove the reference
                map.remove(key, v);
            }
        }

        return true;
    }

    public static <K extends Comparable<K>, V> LinkedHashMap<K, V> sortByKey(Map<K, V> map, boolean ascending) {
        return map.entrySet()
                .stream()
                .sorted(ascending ? Map.Entry.comparingByKey() : Map.Entry.<K, V>comparingByKey().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldVal, newVal) -> oldVal,
                        LinkedHashMap::new
                ));
    }

    public static <K, V extends Comparable<V>> LinkedHashMap<K, V> sortByValue(Map<K, V> map, boolean ascending) {
        return map.entrySet()
                .stream()
                .sorted(ascending ? Map.Entry.comparingByValue() : Map.Entry.<K, V>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (oldVal, newVal) -> oldVal,
                        LinkedHashMap::new
                ));
    }

    public static Map<String, String> invertMap(Map<String, String> map) {
        Map<String, String> reversedMap = new HashMap<>();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            reversedMap.put(entry.getValue(), entry.getKey());
        }

        return reversedMap;
    }

    public static <T extends Number> T parseAs(Class<T> clazz, String input) {
         if (clazz == null) {
             throw new IllegalArgumentException("Class cannot be null");
         }

         if (input == null) {
             throw new IllegalArgumentException("Input cannot be null");
         }

         String value = input.trim();

         try {
             Number parsed;

             if (clazz == Integer.class) {
                 parsed = Integer.valueOf(value);
             } else if (clazz == Long.class) {
                 parsed = Long.valueOf(value);
             } else if (clazz == Double.class) {
                 parsed = Double.valueOf(value);
             } else if (clazz == Float.class) {
                 parsed = Float.valueOf(value);
             } else if (clazz == Short.class) {
                 parsed = Short.valueOf(value);
             } else if (clazz == Byte.class) {
                 parsed = Byte.valueOf(value);
             } else {
                 throw new IllegalArgumentException("Unsupported number type: " + clazz.getName());
             }

             return clazz.cast(parsed);
         }
         catch (NumberFormatException ex) {
             throw new IllegalArgumentException("Invalid number: '" + input + "'", ex);
         }
    }

    public static boolean isValidNumber(String input) {
        try {
            return parseAs(Double.class, input) != null;
        }
        catch (Exception e) {
            return false;
        }
    }

    public static float roundAngle(float input, float nearestDegreeInterval) {
        if (nearestDegreeInterval <= 0) {
            throw new IllegalArgumentException("Argument nearestDegreeInterval must be greater than 0.");
        }

        int numOfPoints = (int) (360 / nearestDegreeInterval);

        float[] points = new float[numOfPoints];

        for (int i = 0; i < numOfPoints; i++) {
            points[i] = i * nearestDegreeInterval;
        }

        return findNearestPoint(input, points);
    }

    public static boolean isParsableAsNumber(String s) {
        try {
            parseAs(Double.class, s);
            return true;
        }
        catch (RuntimeException e) {
            return false;
        }
    }

    public static float findNearestPoint(float input, float[] options) {
        float nearest = 0F;

        for (float option : options) {
            float distance = Math.abs(option - input);

            if (distance < Math.abs(nearest - input)) {
                nearest = option;
            }
        }

        return nearest;
    }

    public static Object castFromString(Field field, String s) throws IllegalAccessException {
        Class<?> type = field.getType();
        if (type == Integer.class || type == int.class) return s == null ? null : Integer.parseInt(s);
        if (type == Long.class || type == long.class) return s == null ? null : Long.parseLong(s);
        if (type == Double.class || type == double.class) return s == null ? null : Double.parseDouble(s);
        if (type == String.class) return s;
        return s;
    }

    public static String generateRandom(Random random, int length) {

        if (random == null) {
            random = CXYZ.random;
        }

        if (length < 1) {
            throw new IllegalArgumentException("parameter `length` must be within [0, ...)");
        }

        StringBuilder builder = new StringBuilder();

        String charSet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890";

        for (int i = 0; i < length; i++) {
            builder.append(charSet.charAt(random.nextInt(0, charSet.length() - 1)));
        }

        return builder.toString();
    }

}
