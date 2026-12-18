package com.pokemonoptimizer.pokemon_optimizer_backend.cups;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.Move;
import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.MoveLookup;
import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.SpeciesLookup;
import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.SpeciesType;

/**
 * Rule lines for people to read, written from a Cup's filters, for the Cups PvPoke ships without any (Battle Frontier,
 * Paw Cup, Gymbreakers). Worded like PvPoke's own lines, so the two kinds sit together in the Cup picker.
 */
final class CupRuleText
{
    private static final String SHADOW_SUFFIX = "_shadow";
    private static final Map<String, String> TAG_NAMES = Map.of("ultrabeast", "Ultra Beast");

    private CupRuleText() {}

    static List<String> describe(CupRules rules, int cpCap, SpeciesLookup species, MoveLookup moves)
    {
        List<CupFilter> include = applying(rules.include(), cpCap);
        List<CupFilter> exclude = applying(rules.exclude(), cpCap);
        List<String> lines = new ArrayList<>();
        lines.add(cpCap >= 10000 ? "No CP limit." : String.format(Locale.US, "Pokémon must be at or below %,d CP to enter.", cpCap));

        boolean onlyIds = include.stream().allMatch(f -> f.filterType().equals("id"));
        for (CupFilter filter : include)
        {
            switch (filter.filterType())
            {
                case "type" -> lines.add("Only " + types(filter.values()) + " Pokémon are eligible.");
                case "tag" -> lines.add("Only " + join(filter.values().stream().map(CupRuleText::tag).toList(), "or") + " Pokémon are eligible.");
                case "dex" -> lines.add("Only Pokémon numbered " + dexRanges(filter.values()) + " are eligible.");
                case "evolution" -> lines.add("Only Pokémon at evolution stage " + join(filter.values(), "or") + " are eligible.");
                case "move" -> lines.add("Only Pokémon with " + join(moveNames(filter.values(), moves), "or") + " are eligible.");
                case "id" -> lines.add((onlyIds ? "Only these Pokémon are eligible: " : "Also eligible: ") + speciesNames(filter.values(), species) + ".");
                default -> { }
            }
        }
        for (CupFilter filter : exclude)
        {
            switch (filter.filterType())
            {
                case "type" -> lines.add(capitalize(types(filter.values())) + " Pokémon are not eligible.");
                case "tag" -> lines.add(join(filter.values().stream().map(CupRuleText::tag).toList(), "and") + " Pokémon are not eligible.");
                case "dex" -> lines.add("Pokémon numbered " + dexRanges(filter.values()) + " are not eligible.");
                case "evolution" -> lines.add("Pokémon at evolution stage " + join(filter.values(), "or") + " are not eligible.");
                case "move" -> lines.add("Pokémon with " + join(moveNames(filter.values(), moves), "or") + " are not eligible.");
                case "id" -> lines.add("The following Pokémon are not allowed: " + speciesNames(filter.values(), species) + ".");
                default -> { }
            }
        }
        return List.copyOf(lines);
    }

    /** The filters that say something at this CP: not empty, and not limited to another League. */
    private static List<CupFilter> applying(List<CupFilter> filters, int cpCap)
    {
        return filters.stream().filter(f -> !f.values().isEmpty() && (f.leagues().isEmpty() || f.leagues().contains(cpCap))).toList();
    }

    /** "Dark-, Fairy-, and Water-type", as PvPoke writes it. */
    private static String types(List<String> types)
    {
        return join(types.stream().map(t -> capitalize(t) + "-").toList(), "and") + "type";
    }

    private static String tag(String tag)
    {
        return TAG_NAMES.getOrDefault(tag, capitalize(tag));
    }

    private static String dexRanges(List<String> values)
    {
        List<String> ranges = new ArrayList<>();
        for (int k = 0; k + 1 < values.size(); k += 2)
        {
            ranges.add(values.get(k).equals(values.get(k + 1)) ? "#" + values.get(k) : "#" + values.get(k) + "–" + values.get(k + 1));
        }
        return join(ranges, "or");
    }

    private static List<String> moveNames(List<String> ids, MoveLookup moves)
    {
        return ids.stream().map(id -> moves.findById(id.toUpperCase(Locale.ROOT)).map(Move::name).orElseGet(() -> fromId(id))).toList();
    }

    /** Names in PvPoke's order; a Shadow listed beside its own species is folded into it. */
    private static String speciesNames(List<String> ids, SpeciesLookup species)
    {
        Set<String> named = new LinkedHashSet<>();
        for (String id : ids)
        {
            boolean shadow = id.endsWith(SHADOW_SUFFIX);
            String base = shadow ? id.substring(0, id.length() - SHADOW_SUFFIX.length()) : id;
            if (shadow && ids.contains(base))
            {
                continue;
            }
            Function<String, String> name = i -> species.findForm(i).map(SpeciesType::speciesName).orElse(null);
            String found = name.apply(id);
            if (found == null && shadow && name.apply(base) != null)
            {
                found = name.apply(base) + " (Shadow)";
            }
            named.add(found != null ? found : fromId(id));
        }
        return join(List.copyOf(named), "and");
    }

    /** A species or move DexPresso doesn't have yet: "brand_new_mon" reads as "Brand New Mon". */
    private static String fromId(String id)
    {
        List<String> words = new ArrayList<>();
        for (String word : id.toLowerCase(Locale.ROOT).split("_"))
        {
            if (!word.isEmpty()) words.add(capitalize(word));
        }
        return String.join(" ", words);
    }

    /** "A", "A and B", "A, B, and C". */
    private static String join(List<String> items, String conjunction)
    {
        if (items.size() <= 1) return String.join("", items);
        if (items.size() == 2) return items.get(0) + " " + conjunction + " " + items.get(1);
        return String.join(", ", items.subList(0, items.size() - 1)) + ", " + conjunction + " " + items.get(items.size() - 1);
    }

    private static String capitalize(String s)
    {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
