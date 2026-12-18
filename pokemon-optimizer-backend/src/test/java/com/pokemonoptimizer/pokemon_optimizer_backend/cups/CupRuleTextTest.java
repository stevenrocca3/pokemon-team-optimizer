package com.pokemonoptimizer.pokemon_optimizer_backend.cups;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.MoveLookup;
import com.pokemonoptimizer.pokemon_optimizer_backend.gamemaster.SpeciesLookup;

/** Rule lines written from a Cup's filters, for the Cups PvPoke gives none (Battle Frontier, Paw Cup, Gymbreakers). */
public class CupRuleTextTest
{
    private static final SpeciesLookup SPECIES = new SpeciesLookup();
    private static final MoveLookup MOVES = new MoveLookup();

    private static CupFilter filter(String type, String... values)
    {
        return new CupFilter(type, List.of(values), List.of(), false);
    }

    private static List<String> describe(List<CupFilter> include, List<CupFilter> exclude, int cp)
    {
        return CupRuleText.describe(new CupRules(include, exclude), cp, SPECIES, MOVES);
    }

    @Test
    public void typesAddedSpeciesAndBansReadLikePvPokesOwnRules()
    {   // Gymbreakers Invitational Season 7, cut down
        List<String> rules = describe(
            List.of(filter("type", "dark", "fairy", "water"), filter("id", "rillaboom", "clodsire")),
            List.of(filter("tag", "shadow", "mega"), filter("id", "empoleon", "corviknight")), 1500);

        assertThat(rules).containsExactly(
            "Pokémon must be at or below 1,500 CP to enter.",
            "Only Dark-, Fairy-, and Water-type Pokémon are eligible.",
            "Also eligible: Rillaboom and Clodsire.",
            "Shadow and Mega Pokémon are not eligible.",
            "The following Pokémon are not allowed: Empoleon and Corviknight.");
    }

    @Test
    public void aSpeciesOnlyCupListsWhoCanEnterAndFoldsShadowsIntoTheirSpecies()
    {   // Paw Cup: a list of species and nothing else; Arcanine's Shadow is named alongside it
        List<String> rules = describe(List.of(filter("id", "arcanine", "arcanine_shadow", "boltund", "entei_shadow")), List.of(), 1500);

        assertThat(rules).containsExactly(
            "Pokémon must be at or below 1,500 CP to enter.",
            "Only these Pokémon are eligible: Arcanine, Boltund, and Entei (Shadow).");
    }

    @Test
    public void masterLeagueHasNoCapAndEmptyFiltersSayNothing()
    {   // Battle Frontier (Master): bans only; Spectral Cup ships an empty id filter
        List<String> rules = describe(List.of(filter("id")), List.of(filter("id", "metagross_mega"), filter("type")), 10000);

        assertThat(rules).containsExactly("No CP limit.", "The following Pokémon are not allowed: Metagross (Mega).");
    }

    @Test
    public void excludedTypesMovesAndUnknownSpeciesStillRead()
    {   // a species newer than DexPresso's data is named from its id rather than left out
        List<String> rules = describe(List.of(),
            List.of(filter("type", "steel"), filter("move", "RETURN"), filter("id", "brand_new_mon")), 2500);

        assertThat(rules).containsExactly(
            "Pokémon must be at or below 2,500 CP to enter.",
            "Steel-type Pokémon are not eligible.",
            "Pokémon with Return are not eligible.",
            "The following Pokémon are not allowed: Brand New Mon.");
    }

    @Test
    public void aFilterForAnotherLeagueIsLeftOut()
    {
        CupFilter ultraOnly = new CupFilter("type", List.of("dragon"), List.of(2500), false);

        assertThat(describe(List.of(ultraOnly), List.of(), 1500)).containsExactly("Pokémon must be at or below 1,500 CP to enter.");
    }
}
