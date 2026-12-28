package org.gbif.nameparser.util;

import org.gbif.nameparser.api.*;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 *
 */
public class NameFormatterTest {
  ParsedName pn;
  
  @Before
  public void init() {
    pn = new ParsedName();
  }
  
  
  @Test
  public void testFullAuthorship() throws Exception {
    assertNull(pn.authorshipComplete());

    pn.setCombinationAuthorship(Authorship.authors("L."));
    assertEquals("L.", pn.authorshipComplete());

    pn.setBasionymAuthorship(Authorship.authors("Bassier"));
    assertEquals("(Bassier) L.", pn.authorshipComplete());
    assertEquals("(Bassier) L.", pn.authorshipComplete());
    
    pn.getCombinationAuthorship().getAuthors().add("Rohe");
    assertEquals("(Bassier) L. & Rohe", pn.authorshipComplete());
    assertEquals("(Bassier) L. & Rohe", pn.authorshipComplete());
    
    pn.getCombinationAuthorship().setSanctioningAuthor("Fr.");
    assertEquals("(Bassier) L. & Rohe : Fr.", pn.authorshipComplete());
  }
  
  @Test
  public void testFullAuthorshipSanctioning() throws Exception {
    Authorship comb = Authorship.authors("L.");
    comb.setSanctioningAuthor("Pers.");
    pn.setCombinationAuthorship(comb);
    assertEquals("L. : Pers.", pn.authorshipComplete());
  }

  /** Imprint year (now on the Authorship) renders in canonicalComplete but not canonical. */
  @Test
  public void imprintYearRendering() throws Exception {
    // imprint next to the combination year: "Storr, 1970 [1969]"
    pn.setGenus("Ctenotus");
    pn.setSpecificEpithet("alacer");
    pn.setRank(Rank.SPECIES);
    pn.setCode(NomCode.ZOOLOGICAL);
    Authorship comb = Authorship.authors("Storr");
    comb.setYear("1970");
    comb.setImprintYear("1969");
    pn.setCombinationAuthorship(comb);
    assertEquals("Ctenotus alacer Storr, 1970 [1969]", NameFormatter.canonicalComplete(pn));
    // the imprint year is part of the authorship, so it shows wherever the authorship shows
    assertEquals("Ctenotus alacer Storr, 1970 [1969]", NameFormatter.canonical(pn));
    assertEquals("Ctenotus alacer", NameFormatter.canonicalWithoutAuthorship(pn));

    // imprint inside the basionym brackets: "(Peters, 1876 [1877])"
    ParsedName bn = new ParsedName();
    bn.setGenus("Anomalopus");
    bn.setSpecificEpithet("truncatus");
    bn.setRank(Rank.SPECIES);
    bn.setCode(NomCode.ZOOLOGICAL);
    Authorship bas = Authorship.authors("Peters");
    bas.setYear("1876");
    bas.setImprintYear("1877");
    bn.setBasionymAuthorship(bas);
    assertEquals("Anomalopus truncatus (Peters, 1876 [1877])", NameFormatter.canonicalComplete(bn));
    assertEquals("Anomalopus truncatus (Peters, 1876 [1877])", NameFormatter.canonical(bn));
  }

  /** A year established from external evidence is cited in square brackets (ICZN Rec. 22A.2.3). */
  @Test
  public void bracketedYearRendering() throws Exception {
    Authorship comb = Authorship.yearAuthors("1851", "Westwood");
    comb.setBracketedYear(true);
    assertEquals("Westwood, [1851]", NameFormatter.authorString(comb, true, NomCode.ZOOLOGICAL));
    assertEquals("Westwood", NameFormatter.authorString(comb, false, NomCode.ZOOLOGICAL));

    // inside the basionym brackets: "(Hübner, [1819])"
    pn.setGenus("Acleris");
    pn.setSpecificEpithet("aspersana");
    pn.setRank(Rank.SPECIES);
    pn.setCode(NomCode.ZOOLOGICAL);
    Authorship bas = Authorship.yearAuthors("1819", "Hübner");
    bas.setBracketedYear(true);
    pn.setBasionymAuthorship(bas);
    assertEquals("Acleris aspersana (Hübner, [1819])", NameFormatter.canonicalComplete(pn));

    // it is part of what makes two authorships equal
    Authorship plain = Authorship.yearAuthors("1851", "Westwood");
    assertNotEquals(plain, comb);
  }

  /** The authors of the work a name was published in follow "in" (ICN Art. 46.2, ICZN Rec. 51E). */
  @Test
  public void inAuthorRendering() throws Exception {
    Authorship comb = Authorship.yearAuthors("1817", "Natterer");
    comb.setInAuthors(List.of("Kuhl"));
    assertEquals("Natterer in Kuhl, 1817", NameFormatter.authorString(comb, true, NomCode.ZOOLOGICAL));
    assertEquals("Natterer in Kuhl", NameFormatter.authorString(comb, false, NomCode.ZOOLOGICAL));

    // with ex authors and an in team
    Authorship bot = Authorship.authors("DC.");
    bot.setExAuthors(List.of("Boucher"));
    bot.setInAuthors(List.of("Lam.", "DC."));
    assertEquals("Boucher ex DC. in Lam. & DC.", NameFormatter.authorString(bot, true, NomCode.BOTANICAL));

    // inside the basionym brackets and in the combination
    pn.setGenus("Aus");
    pn.setSpecificEpithet("bus");
    pn.setRank(Rank.SPECIES);
    pn.setCode(NomCode.ZOOLOGICAL);
    Authorship bas = Authorship.yearAuthors("1900", "Smith");
    bas.addInAuthor("Jones");
    pn.setBasionymAuthorship(bas);
    Authorship comb2 = Authorship.yearAuthors("1920", "Brown");
    comb2.addInAuthor("Miller");
    pn.setCombinationAuthorship(comb2);
    assertEquals("Aus bus (Smith in Jones, 1900) Brown in Miller, 1920", NameFormatter.canonicalComplete(pn));

    // in authors without authors are not rendered
    Authorship orphan = Authorship.yearAuthors("1817");
    orphan.addInAuthor("Kuhl");
    assertEquals("1817", NameFormatter.authorString(orphan, true, NomCode.ZOOLOGICAL));
  }

  @Test
  public void anonymousAuthorship() throws Exception {
    Authorship anon = new Authorship();
    anon.setAnonymous(true);
    anon.setYear("1830");
    assertEquals("Anon., 1830", NameFormatter.authorString(anon, true, NomCode.ZOOLOGICAL));
    assertEquals("Anon., 1830", NameFormatter.authorString(anon, true, null));
    assertEquals("anon., 1830", NameFormatter.authorString(anon, true, NomCode.BOTANICAL));
    assertEquals("anon.", NameFormatter.authorString(anon, false, NomCode.CULTIVARS));
    assertEquals("Anon. 1830", NameFormatter.authorString(anon, true, NomCode.BACTERIAL));

    // ex author of an anonymous publication: "Sw. ex anon."
    Authorship ex = new Authorship();
    ex.setAnonymous(true);
    ex.setExAuthors(List.of("Sw."));
    assertEquals("Sw. ex anon.", NameFormatter.authorString(ex, true, NomCode.BOTANICAL));

    // attributed authors in square brackets, inside the basionym parentheses too
    pn.setGenus("Agrotis");
    pn.setSpecificEpithet("segetum");
    pn.setRank(Rank.SPECIES);
    pn.setCode(NomCode.ZOOLOGICAL);
    Authorship bas = Authorship.yearAuthors("1775", "Denis", "Schiffermüller");
    bas.setAnonymous(true);
    pn.setBasionymAuthorship(bas);
    assertEquals("Agrotis segetum ([Denis & Schiffermüller], 1775)", NameFormatter.canonicalComplete(pn));

    // a botanical anonymous combination after a basionym: "(Fr.) anon."
    ParsedName bn = new ParsedName();
    bn.setGenus("Acetabula");
    bn.setSpecificEpithet("acetabulum");
    bn.setRank(Rank.SPECIES);
    bn.setCode(NomCode.BOTANICAL);
    bn.setBasionymAuthorship(Authorship.authors("L."));
    Authorship comb = new Authorship();
    comb.setAnonymous(true);
    bn.setCombinationAuthorship(comb);
    assertEquals("Acetabula acetabulum (L.) anon.", NameFormatter.canonicalComplete(bn));
  }

  @Test
  public void sanctioningAuthor() throws Exception {
    // a sanctioned basionym keeps its sanctioning author inside the brackets (ICN Art. 15, Rec. 50E)
    ParsedName pn = new ParsedName();
    pn.setGenus("Merulius");
    pn.setSpecificEpithet("lacrimans");
    pn.setRank(Rank.SPECIES);
    pn.setCode(NomCode.BOTANICAL);
    Authorship bas = Authorship.authors("Wulfen");
    bas.setSanctioningAuthor("Fr.");
    pn.setBasionymAuthorship(bas);
    pn.setCombinationAuthorship(Authorship.authors("Schum."));
    assertEquals("Merulius lacrimans (Wulfen : Fr.) Schum.", NameFormatter.canonicalComplete(pn));

    // a sanctioned combination, after its year as before
    ParsedName bn = new ParsedName();
    bn.setGenus("Boletus");
    bn.setSpecificEpithet("edulis");
    bn.setRank(Rank.SPECIES);
    bn.setCode(NomCode.BOTANICAL);
    Authorship comb = Authorship.yearAuthors("1821", "Bull.");
    comb.setSanctioningAuthor("Fr.");
    bn.setCombinationAuthorship(comb);
    assertEquals("Boletus edulis Bull., 1821 : Fr.", NameFormatter.canonicalComplete(bn));
  }

  /** The genus author of an infrageneric name renders in canonicalComplete but not canonical. */
  @Test
  public void genericAuthorshipRendering() throws Exception {
    pn.setGenus("Cordia");
    pn.setInfragenericEpithet("Salimori");
    pn.setRank(Rank.SECTION_BOTANY);
    pn.setCode(NomCode.BOTANICAL);
    CombinedAuthorship generic = new CombinedAuthorship();
    generic.setBasionymAuthorship(Authorship.authors("Adans."));
    generic.setCombinationAuthorship(Authorship.authors("Kuntze"));
    pn.setGenericAuthorship(generic);
    assertEquals("Cordia (Adans.) Kuntze sect. Salimori", NameFormatter.canonicalComplete(pn));
    assertEquals("Cordia sect. Salimori", NameFormatter.canonical(pn));
    assertEquals("Cordia sect. Salimori", NameFormatter.canonicalWithoutAuthorship(pn));
  }

  /** The cultivar author follows the cultivar epithet; the species author precedes it (complete only). */
  @Test
  public void cultivarAuthorshipRendering() throws Exception {
    pn.setGenus("Acer");
    pn.setSpecificEpithet("campestre");
    pn.setCultivarEpithet("Elsrijk");
    pn.setRank(Rank.CULTIVAR);
    pn.setCode(NomCode.CULTIVARS);
    pn.setCombinationAuthorship(Authorship.authors("Broerse"));
    CombinedAuthorship specific = new CombinedAuthorship();
    specific.setCombinationAuthorship(Authorship.authors("L."));
    pn.setSpecificAuthorship(specific);
    assertEquals("Acer campestre L. 'Elsrijk' Broerse", NameFormatter.canonicalComplete(pn));
    assertEquals("Acer campestre 'Elsrijk' Broerse", NameFormatter.canonical(pn));
  }

  /** The species author of a below-species name renders in canonicalComplete but not canonical. */
  @Test
  public void specificAuthorshipRendering() throws Exception {
    pn.setGenus("Acer");
    pn.setSpecificEpithet("campestre");
    pn.setInfraspecificEpithet("hebecarpum");
    pn.setRank(Rank.SUBSPECIES);
    pn.setCode(NomCode.BOTANICAL);
    pn.setCombinationAuthorship(Authorship.authors("Bar"));
    CombinedAuthorship specific = new CombinedAuthorship();
    specific.setCombinationAuthorship(Authorship.authors("L."));
    pn.setSpecificAuthorship(specific);
    assertEquals("Acer campestre L. subsp. hebecarpum Bar", NameFormatter.canonicalComplete(pn));
    assertEquals("Acer campestre subsp. hebecarpum Bar", NameFormatter.canonical(pn));
    // zoological subspecies without marker
    pn.setCode(NomCode.ZOOLOGICAL);
    assertEquals("Acer campestre L. hebecarpum Bar", NameFormatter.canonicalComplete(pn));
    assertEquals("Acer campestre hebecarpum Bar", NameFormatter.canonical(pn));
  }
  
  @Test
  public void testCandidatus() throws Exception {
    pn.setUninomial("Endowatersipora");
    pn.setCandidatus(true);
    assertEquals("\"Candidatus Endowatersipora\"", pn.canonicalName());
    
    pn.setUninomial(null);
    pn.setGenus("Protochlamydia");
    pn.setSpecificEpithet("amoebophila");
    pn.setCandidatus(true);
    pn.setCombinationAuthorship(Authorship.yearAuthors("2005", "Collingro"));
    assertEquals("\"Candidatus Protochlamydia amoebophila\" Collingro, 2005", pn.canonicalName());
  }
  
  @Test
  public void inedNames() throws Exception {
    pn.setGenus("Acranthera");
    pn.setSpecificEpithet("virescens");
    pn.setBasionymAuthorship(Authorship.authors("Ridl."));
    pn.setCode(NomCode.BOTANICAL);
    pn.setManuscript(true);
    pn.setNomenclaturalNote("ined.");
    assertEquals("Acranthera virescens (Ridl.)", pn.canonicalName());
    assertEquals("Acranthera virescens (Ridl.), ined.", pn.canonicalNameComplete());
    assertEquals("<i>Acranthera</i> <i>virescens</i> (Ridl.), ined.", NameFormatter.canonicalCompleteHtml(pn));
    
    assertEquals("Acranthera virescens (Ridl.)", pn.canonicalName());
    assertEquals("Acranthera virescens (Ridl.), ined.", pn.canonicalNameComplete());
    assertEquals("<i>Acranthera</i> <i>virescens</i> (Ridl.), ined.", NameFormatter.canonicalCompleteHtml(pn));
  }

  @Test
  public void testCultivar() throws Exception {
    pn.setUninomial("Symphoricarpos");
    pn.setCode(NomCode.CULTIVARS);
    assertEquals("Symphoricarpos", pn.canonicalName());
    
    pn.setUninomial(null);
    pn.setGenus("Symphoricarpos");
    pn.setCultivarEpithet("mother of pearl");
    assertEquals("Symphoricarpos 'mother of pearl'", pn.canonicalName());
    
    pn.setRank(Rank.CULTIVAR);
    assertEquals("Symphoricarpos 'mother of pearl'", pn.canonicalName());
    
    pn.setGenus("Primula");
    pn.setCultivarEpithet("Border Auricula");
    assertEquals("Primula 'Border Auricula'", pn.canonicalName());
    
    pn.setRank(Rank.CULTIVAR_GROUP);
    assertEquals("Primula Border Auricula Group", pn.canonicalName());
    
    pn.setRank(Rank.GREX);
    assertEquals("Primula Border Auricula gx", pn.canonicalName());
    
    pn.setSpecificEpithet("boothii");
    assertEquals("Primula boothii Border Auricula gx", pn.canonicalName());
    
    pn.setRank(Rank.CULTIVAR_GROUP);
    assertEquals("Primula boothii Border Auricula Group", pn.canonicalName());
  }
  
  @Test
  @Ignore("currently expected to be handled externally")
  public void testCanonicalAscii() throws Exception {
    pn.setGenus("Abies");
    pn.setSpecificEpithet("vülgårîs");
    pn.setInfraspecificEpithet("æbiéñtø");
    
    assertName("Abies vulgaris aebiento", "Abies vülgårîs aebiéñtø");
  }
  
  @Test
  public void testUnparsableCanonical() throws Exception {
    pn.setType(NameType.PLACEHOLDER);
    pn.setState(ParsedName.State.NONE);
    assertNameNull();
  }
  
  @Test
  public void testUninomials() throws Exception {
    pn.setUninomial("Abies");
    assertEquals("Abies", pn.canonicalName());
    
    pn.setCombinationAuthorship(Authorship.yearAuthors("1877"));
    assertEquals("Abies 1877", pn.canonicalName());
    
    pn.getCombinationAuthorship().setAuthors(List.of("Mill."));
    assertEquals("Abies Mill., 1877", pn.canonicalName());
    
    pn.setNotho(NamePart.GENERIC);
    assertEquals("× Abies Mill., 1877", pn.canonicalName());
  }

  @Test
  public void testGraftChimaera() throws Exception {
    pn.setUninomial("+Crataegomespilus");
    assertTrue(pn.isGraftChimaera());
    assertNull(pn.getNotho());
    assertEquals("+ Crataegomespilus", pn.canonicalName());
    assertEquals("Crataegomespilus", NameFormatter.canonicalMinimal(pn));

    pn = new ParsedName();
    pn.setGenus("Laburnocytisus");
    pn.setCultivarEpithet("Adamii");
    pn.setRank(Rank.CULTIVAR);
    pn.setGraftChimaera(true);
    assertEquals("+ Laburnocytisus 'Adamii'", pn.canonicalName());
  }
  
  @Test
  public void testEtAl() throws Exception {
    pn.setGenus("Abies");
    pn.setSpecificEpithet("arnoldi");
    pn.setRank(Rank.SPECIES);
    assertEquals("Abies arnoldi", pn.canonicalNameComplete());

    pn.setCombinationAuthorship(Authorship.authors("Peter", "Fränzl", "Jung"));
    assertEquals("Abies arnoldi Peter, Fränzl & Jung", pn.canonicalNameComplete());
  
    pn.getCombinationAuthorship().getAuthors().add("al");
    assertEquals("Abies arnoldi Peter, Fränzl, Jung et al.", pn.canonicalNameComplete());
  
    pn.getCombinationAuthorship().getAuthors().add("al.");
    assertEquals("Abies arnoldi Peter, Fränzl, Jung, al et al.", pn.canonicalNameComplete());
  }
  
  @Test
  public void testIndet() throws Exception {
    pn.setGenus("Abies");
    pn.setSpecificEpithet("arnoldi");
    pn.setRank(Rank.SUBSPECIES);
    assertEquals("Abies arnoldi ssp.", pn.canonicalName());
  
    pn = new ParsedName();
    pn.setGenus("Ocymyrmex");
    pn.setInfragenericEpithet("Weitzaeckeri");
    pn.setInfraspecificEpithet("arnoldi");
    pn.setRank(Rank.SUBSPECIES);
    assertEquals("Ocymyrmex subsp. arnoldi", pn.canonicalName());
    pn = new ParsedName();
    
    pn.setNomenclaturalNote("sp.nov.");
    for (Rank r : Rank.values()) {
      pn.setRank(r);
      assertNull(pn.canonicalName());
      assertEquals("sp.nov.", pn.canonicalNameComplete());
    }
    
    pn.setGenus("Abies");
    pn.setRank(Rank.UNRANKED);
    assertEquals("Abies", pn.canonicalName());
    
    pn.setRank(Rank.SPECIES);
    assertEquals("Abies sp.", pn.canonicalName());
    
    pn.setSpecificEpithet("alba");
    assertEquals("Abies alba", pn.canonicalName());
  }

  @Test
  public void testInformal() throws Exception {
    // molecular provisional species with a captured phrase tag
    assertEquals("Rhizobium sp. RMCC TR1811",
        NameFormatter.canonical(informal("Rhizobium", Rank.GENUS, Rank.SPECIES, "RMCC TR1811")));
    // numbered placeholder
    assertEquals("Allium sp. 1",
        NameFormatter.canonical(informal("Allium", Rank.GENUS, Rank.SPECIES, "1")));
    // bare "Genus sp." — no phrase; a higher-taxon anchor still sits in the genus slot
    assertEquals("Ichneumonidae sp.",
        NameFormatter.canonical(informal("Ichneumonidae", Rank.GENUS, Rank.SPECIES, null)));
    // informal group — UNRANKED, the phrase carries the designation (no synthetic sp.)
    assertEquals("Bartonella group",
        NameFormatter.canonical(informal("Bartonella", Rank.GENUS, Rank.UNRANKED, "group")));
    // a phrase opening with an organism label, a qualifier or an underscore designation spells
    // out the indetermination itself: no synthetic sp. (gbif/name-parser-rust#77)
    assertEquals("Holophagaceae bacterium UBA692",
        NameFormatter.canonical(informal("Holophagaceae", Rank.FAMILY, Rank.SPECIES, "bacterium UBA692")));
    assertEquals("Wolbachia endosymbiont of Aprostocetus sp.",
        NameFormatter.canonical(informal("Wolbachia", Rank.GENUS, Rank.SPECIES, "endosymbiont of Aprostocetus sp.")));
    assertEquals("Bathyarchaeota archaeon A05DMB-11",
        NameFormatter.canonical(informal("Bathyarchaeota", Rank.PHYLUM, Rank.SPECIES, "archaeon A05DMB-11")));
    assertEquals("Formicidae cf.",
        NameFormatter.canonical(informal("Formicidae", Rank.FAMILY, Rank.SPECIES, "cf.")));
    assertEquals("Aulocalyx n_sp_NIWA_SO254",
        NameFormatter.canonical(informal("Aulocalyx", Rank.GENUS, Rank.SPECIES, "n_sp_NIWA_SO254")));
    // a label inside a word is no label
    assertEquals("Bacteroides sp. bacteriophage-free",
        NameFormatter.canonical(informal("Bacteroides", Rank.GENUS, Rank.SPECIES, "bacteriophage-free")));
  }

  /**
   * A phrase that spells out its marker itself gets no synthetic one, as the Rust engine's formatter
   * writes it: an aggregate marker, a marker glued to its number, a sp. after the words before it,
   * and an infraspecific rank's marker in any spelling (gbif/name-parser-rust#252, #242, #16).
   */
  @Test
  public void testPhraseSpellsOutTheMarker() throws Exception {
    assertEquals("Acalitus agg. brevitarsus/phyllereus",
        NameFormatter.canonical(informal("Acalitus", Rank.GENUS, Rank.SPECIES_AGGREGATE, "agg. brevitarsus/phyllereus")));
    assertEquals("Acalitus agg.",
        NameFormatter.canonical(informal("Acalitus", Rank.GENUS, Rank.SPECIES_AGGREGATE, "agg.")));
    assertEquals("Dynestinae sp2",
        NameFormatter.canonical(informal("Dynestinae", Rank.GENUS, Rank.SPECIES, "sp2")));
    assertEquals("Prionospio iberian canyons sp. c",
        NameFormatter.canonical(informal("Prionospio", Rank.GENUS, Rank.SPECIES, "iberian canyons sp. c")));
    assertEquals("Jardinella n. sp. keel",
        NameFormatter.canonical(informal("Jardinella", Rank.GENUS, Rank.SPECIES, "n. sp. keel")));
    assertEquals("Forcipata n sp. ancantha",
        NameFormatter.canonical(informal("Forcipata", Rank.GENUS, Rank.SPECIES, "n sp. ancantha")));
    assertEquals("Emblyna n. sp1",
        NameFormatter.canonical(informal("Emblyna", Rank.GENUS, Rank.SPECIES, "n. sp1")));
    // a phrase without a marker still gets one
    assertEquals("Allium sp. 1",
        NameFormatter.canonical(informal("Allium", Rank.GENUS, Rank.SPECIES, "1")));

    // an infraspecific rank's own marker, in any spelling, on a species
    ParsedName alternatives = informal("Sylvia", Rank.GENUS, Rank.SUBSPECIES, "subsp. inornata/iberiae");
    alternatives.setSpecificEpithet("cantillans");
    assertEquals("Sylvia cantillans subsp. inornata/iberiae", NameFormatter.canonical(alternatives));
    alternatives.setPhrase("ssp. inornata/iberiae");
    assertEquals("Sylvia cantillans ssp. inornata/iberiae", NameFormatter.canonical(alternatives));
    alternatives.setRank(Rank.VARIETY);
    alternatives.setPhrase("var. inornata/iberiae");
    assertEquals("Sylvia cantillans var. inornata/iberiae", NameFormatter.canonical(alternatives));
    // ... and on a genus
    assertEquals("Trachelomonas strain T101",
        NameFormatter.canonical(informal("Trachelomonas", Rank.GENUS, Rank.STRAIN, "strain T101")));
    // a designation without the marker still gets it
    ParsedName designation = informal("Grevillea", Rank.GENUS, Rank.SUBSPECIES, "Busselton (G.J.Keighery s.n. 28/8/1985)");
    designation.setSpecificEpithet("brachystylis");
    assertEquals("Grevillea brachystylis ssp. Busselton (G.J.Keighery s.n. 28/8/1985)", NameFormatter.canonical(designation));
  }

  @Test
  public void testCanonicalParseResult() throws Exception {
    // Parsed -> the ParsedName's canonical form
    pn.setGenus("Abies");
    pn.setSpecificEpithet("alba");
    pn.setRank(Rank.SPECIES);
    assertEquals("Abies alba", NameFormatter.canonical(new ParseResult.Parsed(pn)));
    // an informal name is a parsed name too
    assertEquals("Serratia sp. RE1-2a",
        NameFormatter.canonical(new ParseResult.Parsed(informal("Serratia", Rank.GENUS, Rank.SPECIES, "RE1-2a"))));
    // Unparsable -> the verbatim input, unchanged
    assertEquals("Tobacco mosaic virus",
        NameFormatter.canonical(new ParseResult.Unparsable(NameType.OTHER, "Tobacco mosaic virus")));
  }

  @Test
  public void testCanonicalNameOnParseResult() throws Exception {
    // the ParseResult.canonicalName() instance method delegates to NameFormatter.canonical(ParseResult)
    // and is available on both variants
    pn.setGenus("Abies");
    pn.setSpecificEpithet("alba");
    pn.setRank(Rank.SPECIES);
    ParseResult parsed = new ParseResult.Parsed(pn);
    assertEquals("Abies alba", parsed.canonicalName());

    ParseResult informal = new ParseResult.Parsed(informal("Serratia", Rank.GENUS, Rank.SPECIES, "RE1-2a"));
    assertEquals("Serratia sp. RE1-2a", informal.canonicalName());

    ParseResult unparsable = new ParseResult.Unparsable(NameType.OTHER, "Tobacco mosaic virus");
    assertEquals("Tobacco mosaic virus", unparsable.canonicalName());
  }

  @Test
  public void testCanonicalNameCompleteOnParseResult() throws Exception {
    // the ParseResult.canonicalNameComplete() instance method delegates to NameFormatter.canonicalComplete(ParseResult)
    pn.setGenus("Abies");
    pn.setSpecificEpithet("alba");
    pn.setRank(Rank.SPECIES);
    pn.setCombinationAuthorship(Authorship.yearAuthors("1768", "Mill."));
    pn.setTaxonomicNote("sensu lato");
    ParseResult parsed = new ParseResult.Parsed(pn);
    assertEquals(NameFormatter.canonicalComplete(pn), parsed.canonicalNameComplete());
    assertEquals("Abies alba Mill., 1768 sensu lato", parsed.canonicalNameComplete());

    ParseResult informal = new ParseResult.Parsed(informal("Serratia", Rank.GENUS, Rank.SPECIES, "RE1-2a"));
    assertEquals("Serratia sp. RE1-2a", informal.canonicalNameComplete());

    ParseResult unparsable = new ParseResult.Unparsable(NameType.OTHER, "Tobacco mosaic virus");
    assertEquals("Tobacco mosaic virus", unparsable.canonicalNameComplete());
  }

  @Test
  public void testInformalCandidatus() throws Exception {
    ParsedName informal = informal("Pelagibacter", Rank.GENUS, Rank.SPECIES, "sp. HTCC7211");
    informal.setCode(NomCode.BACTERIAL);
    informal.setCandidatus(true);
    assertEquals("\"Candidatus Pelagibacter\" sp. HTCC7211", NameFormatter.canonical(informal));
  }

  /**
   * An informal name as the parser returns it: a genus anchor in the genus slot, a higher one in the
   * uninomial slot, the provisional designation in the phrase.
   */
  private static ParsedName informal(String taxon, Rank taxonRank, Rank rank, String phrase) {
    ParsedName pn = new ParsedName();
    pn.setType(NameType.INFORMAL);
    pn.setRank(rank);
    pn.setPhrase(phrase);
    if (taxonRank == Rank.GENUS) {
      pn.setGenus(taxon);
    } else {
      pn.setUninomial(taxon);
    }
    return pn;
  }

  @Test
  public void testAuthorship() throws Exception {
    pn.setBasionymAuthorship(Authorship.yearAuthors("1999", "Carl."));
    assertEquals("(Carl., 1999)", NameFormatter.authorshipComplete(pn));

    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill."));
    assertEquals("(Carl., 1999) Mill., 1887", NameFormatter.authorshipComplete(pn));

    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill.", "Döring", "Banki", "Robertson"));
    assertEquals("(Carl., 1999) Mill., Döring, Banki & Robertson, 1887", NameFormatter.authorshipComplete(pn));

    pn.setCode(NomCode.BACTERIAL);
    assertEquals("(Carl. 1999) Mill. et al. 1887", NameFormatter.authorshipComplete(pn));

    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill.", "Döring"));
    assertEquals("(Carl. 1999) Mill. & Döring 1887", NameFormatter.authorshipComplete(pn));

    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill."));
    assertEquals("(Carl. 1999) Mill. 1887", NameFormatter.authorshipComplete(pn));

    // Botanical names usually omit the year, but the ICN doesn't forbid it (some Fungi
    // groups cite it) — so when a year is present it is still rendered.
    pn.setCode(NomCode.BOTANICAL);
    assertEquals("(Carl., 1999) Mill., 1887", NameFormatter.authorshipComplete(pn));
  }
  
  @Test
  public void testInfraspecOnly() throws Exception {
    pn.setInfraspecificEpithet("vulgaris");
    assertEquals("vulgaris", NameFormatter.canonical(pn));
    assertEquals("vulgaris", NameFormatter.canonicalWithoutAuthorship(pn));
    
    pn.setSpecificEpithet("carrera");
    assertEquals("carrera vulgaris", NameFormatter.canonical(pn));
    assertEquals("carrera vulgaris", NameFormatter.canonicalWithoutAuthorship(pn));
    
    pn.setRank(Rank.SUBSPECIES);
    pn.setSpecificEpithet(null);
    pn.setCode(NomCode.BOTANICAL);
    assertEquals("subsp. vulgaris", NameFormatter.canonical(pn));
    assertEquals("subsp. vulgaris", NameFormatter.canonicalWithoutAuthorship(pn));
    
    pn.setSpecificEpithet("carrera");
    assertEquals("carrera subsp. vulgaris", NameFormatter.canonical(pn));
    assertEquals("carrera subsp. vulgaris", NameFormatter.canonicalWithoutAuthorship(pn));

    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill."));
    assertEquals("carrera subsp. vulgaris Mill., 1887", NameFormatter.canonical(pn));
  }
  
  @Test
  public void testCanonicalNames() throws Exception {
    pn.setGenus("Abies");
    assertEquals("Abies", pn.canonicalName());
    
    pn.setSpecificEpithet("alba");
    assertEquals("Abies alba", pn.canonicalName());
    
    pn = new ParsedName();
    pn.setGenus("Abies");
    pn.setSpecificEpithet("alba");
    pn.setRank(Rank.VARIETY);
    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill."));
    pn.setBasionymAuthorship(Authorship.authors("Carl."));
    pn.setNotho(NamePart.GENERIC);
    pn.setInfraspecificEpithet("alpina");
    pn.setTaxonomicNote("Döring");
    pn.setNomenclaturalNote("nom. illeg.");
    
    assertEquals("Abies alba alpina", NameFormatter.canonicalMinimal(pn));
    assertEquals("× Abies alba var. alpina", NameFormatter.canonicalWithoutAuthorship(pn));
    assertEquals("× Abies alba var. alpina (Carl.) Mill., 1887", NameFormatter.canonical(pn));
    assertEquals("× Abies alba var. alpina (Carl.) Mill., 1887 Döring, nom. illeg.", NameFormatter.canonicalComplete(pn));
  }
  
  @Test
  public void epithetQualifiers() throws Exception {
    pn.setGenus("Abies");
    pn.setSpecificEpithet("alba");
    pn.setEpithetQualifier(NamePart.SPECIFIC, "aff.");
    assertEquals("Abies alba", NameFormatter.canonicalMinimal(pn));
    assertEquals("Abies aff. alba", pn.canonicalName());
    assertEquals("Abies aff. alba", pn.canonicalNameComplete());
  
    pn.getEpithetQualifier().clear();
    pn.setEpithetQualifier(NamePart.INFRASPECIFIC, "cf.");
    pn.setInfraspecificEpithet("alpina");
    pn.setRank(Rank.VARIETY);
    pn.setCombinationAuthorship(Authorship.yearAuthors("1887", "Mill."));
    pn.setBasionymAuthorship(Authorship.authors("Carl."));
    pn.setNotho(NamePart.GENERIC);
    pn.setNomenclaturalNote("nom. illeg.");
    
    assertEquals("Abies alba alpina", NameFormatter.canonicalMinimal(pn));
    assertEquals("× Abies alba cf. var. alpina (Carl.) Mill., 1887", NameFormatter.canonical(pn));
    assertEquals("× Abies alba cf. var. alpina (Carl.) Mill., 1887, nom. illeg.", NameFormatter.canonicalComplete(pn));
  }

  /**
   * The question mark of a doubted name part stays out of the name, the doubtful flag and the qualifier carry it.
   */
  @Test
  public void questionMarkQualifiers() throws Exception {
    pn.setGenus("Metacnephia");
    pn.setSpecificEpithet("sommermanae");
    pn.setEpithetQualifier(NamePart.SPECIFIC, "?");
    pn.setDoubtful(true);
    assertEquals("Metacnephia sommermanae", pn.canonicalName());
    assertEquals("Metacnephia sommermanae", pn.canonicalNameComplete());

    pn.getEpithetQualifier().clear();
    pn.setEpithetQualifier(NamePart.GENERIC, "?");
    assertEquals("Metacnephia sommermanae", pn.canonicalName());

    pn.getEpithetQualifier().clear();
    pn.setEpithetQualifier(NamePart.SPECIFIC, "cf.");
    assertEquals("Metacnephia cf. sommermanae", pn.canonicalName());
  }
  
  @Test
  public void testCanonicalName() throws Exception {
    assertNull(pn.canonicalName());
    
    pn.setUninomial("Asteraceae");
    pn.setRank(Rank.FAMILY);
    assertEquals("Asteraceae", pn.canonicalName());
    
    pn.setUninomial("Abies");
    pn.setRank(Rank.GENUS);
    pn.setCombinationAuthorship(Authorship.authors("Mill."));
    assertEquals("Abies Mill.", pn.canonicalName());
    
    pn.setRank(Rank.UNRANKED);
    assertEquals("Abies Mill.", pn.canonicalName());
    
    pn.setUninomial(null);
    pn.setInfragenericEpithet("Pinoideae");
    assertEquals("Pinoideae Mill.", pn.canonicalName());
    
    pn.setGenus("Abies");
    pn.setRank(Rank.INFRAGENERIC_NAME);
    assertEquals("Abies (Pinoideae) Mill.", pn.canonicalName());
    
    pn.setRank(Rank.SUBGENUS);
    assertEquals("Abies subg. Pinoideae Mill.", pn.canonicalName());
    
    pn.setCode(NomCode.ZOOLOGICAL);
    assertEquals("Abies (Pinoideae) Mill.", pn.canonicalName());
    
    pn.setInfragenericEpithet(null);
    pn.setSpecificEpithet("alba");
    assertEquals("Abies alba Mill.", pn.canonicalName());
    
    pn.setRank(Rank.SPECIES);
    assertEquals("Abies alba Mill.", pn.canonicalName());
    
    pn.setInfraspecificEpithet("alpina");
    assertEquals("Abies alba alpina Mill.", pn.canonicalName());
    
    pn.setRank(Rank.SUBSPECIES);
    assertEquals("Abies alba alpina Mill.", pn.canonicalName());
    
    pn.setRank(Rank.VARIETY);
    assertEquals("Abies alba var. alpina Mill.", pn.canonicalName());
    
    pn.setCode(NomCode.BOTANICAL);
    pn.setRank(Rank.SUBSPECIES);
    assertEquals("Abies alba subsp. alpina Mill.", pn.canonicalName());
    
    pn.setRank(Rank.VARIETY);
    assertEquals("Abies alba var. alpina Mill.", pn.canonicalName());
    
    pn.setRank(Rank.INFRASPECIFIC_NAME);
    assertEquals("Abies alba alpina Mill.", pn.canonicalName());
    
    pn.setNotho(NamePart.INFRASPECIFIC);
    assertEquals("Abies alba ×alpina Mill.", pn.canonicalName());
    
    pn.setNotho(NamePart.GENERIC);
    assertEquals("× Abies alba alpina Mill.", pn.canonicalName());
  }
  
  @Test
  public void testUnparsable() throws Exception {
    for (NameType t : NameType.values()) {
      if (!t.isParsable()) {
        pn.setType(t);
        for (Rank r : Rank.values()) {
          pn.setRank(r);
          assertName(null, null);
        }
      }
    }
  }
  
  /**
   * https://github.com/Sp2000/colplus-backend/issues/478
   */
  @Test
  public void bacterialInfraspec() throws Exception {
    pn.setGenus("Spirulina");
    pn.setSpecificEpithet("subsalsa");
    pn.setInfraspecificEpithet("subsalsa");
    pn.setRank(Rank.INFRASPECIFIC_NAME);
    assertName(
        "Spirulina subsalsa subsalsa",
        "Spirulina subsalsa subsalsa"
    );
    pn.setCode(NomCode.BACTERIAL);
    assertName(
        "Spirulina subsalsa subsalsa",
        "Spirulina subsalsa subsalsa"
    );
  }
  
  /**
   * http://dev.gbif.org/issues/browse/POR-2624
   */
  @Test
  public void testSubgenus() throws Exception {
    // Brachyhypopomus (Odontohypopomus) Sullivan, Zuanon & Cox Fernandes, 2013
    pn.setGenus("Brachyhypopomus");
    pn.setInfragenericEpithet("Odontohypopomus");
    pn.setCombinationAuthorship(authorship("2013", "Sullivan", "Zuanon", "Cox Fernandes"));
    assertName(
        "Odontohypopomus",
        "Brachyhypopomus Odontohypopomus Sullivan, Zuanon & Cox Fernandes, 2013"
    );
    
    pn.setRank(Rank.INFRAGENERIC_NAME);
    assertName(
        "Odontohypopomus",
        "Brachyhypopomus (Odontohypopomus) Sullivan, Zuanon & Cox Fernandes, 2013"
    );
    
    // with given rank marker it is shown instead of brackets
    pn.setRank(Rank.SUBGENUS);
    assertName(
        "Odontohypopomus",
        "Brachyhypopomus subg. Odontohypopomus Sullivan, Zuanon & Cox Fernandes, 2013"
    );
    
    // but not for zoological names
    pn.setCode(NomCode.ZOOLOGICAL);
    assertName(
        "Odontohypopomus",
        "Brachyhypopomus (Odontohypopomus) Sullivan, Zuanon & Cox Fernandes, 2013"
    );
    
    // Achillea sect. Ptarmica (Mill.) W.D.J.Koch
    pn = new ParsedName();
    pn.setCode(NomCode.BOTANICAL);
    pn.setGenus("Achillea");
    pn.setInfragenericEpithet("Ptarmica");
    pn.setCombinationAuthorship(Authorship.authors("W.D.J.Koch"));
    pn.setBasionymAuthorship(Authorship.authors("Mill."));
    assertName(
        "Ptarmica",
        "Achillea Ptarmica (Mill.) W.D.J.Koch"
    );
    
    pn.setRank(Rank.SECTION_BOTANY);
    assertName(
        "Ptarmica",
        "Achillea sect. Ptarmica (Mill.) W.D.J.Koch"
    );
    
    pn.setGenus(null);
    assertName(
        "Ptarmica",
        "sect. Ptarmica (Mill.) W.D.J.Koch"
    );
    
    pn.setRank(Rank.SUBGENUS);
    pn.setCode(NomCode.ZOOLOGICAL);
    assertName(
        "Ptarmica",
        "subg. Ptarmica (Mill.) W.D.J.Koch"
    );
    
  }

  /**
   * The Prokaryotic Code abbreviates subgenus "subgen." (Rules 10c, 34c) and writes it inside the
   * brackets of a species name (Rule 10c); botany writes "subg." (ICN Art. 21).
   */
  @Test
  public void testBacterialSubgenus() throws Exception {
    ParsedName sub = new ParsedName();
    sub.setGenus("Bacillus");
    sub.setInfragenericEpithet("Aerobacillus");
    sub.setRank(Rank.SUBGENUS);
    assertEquals("Bacillus subg. Aerobacillus", NameFormatter.canonicalComplete(sub));
    sub.setCode(NomCode.BACTERIAL);
    assertEquals("Bacillus subgen. Aerobacillus", NameFormatter.canonicalComplete(sub));

    ParsedName species = new ParsedName();
    species.setGenus("Bacillus");
    species.setInfragenericEpithet("Aerobacillus");
    species.setSpecificEpithet("polymyxa");
    species.setRank(Rank.SPECIES);
    assertEquals("Bacillus (Aerobacillus) polymyxa", NameFormatter.canonicalComplete(species));
    species.setCode(NomCode.BACTERIAL);
    assertEquals("Bacillus (subgen. Aerobacillus) polymyxa", NameFormatter.canonicalComplete(species));
  }

  /**
   * An infraspecific epithet under a bare genus ("Navicula var. fasciata Grunow") is no indetermined
   * name: its author stays, as the Rust engine's formatter writes it.
   */
  @Test
  public void testInfraspecificEpithetUnderAGenusKeepsItsAuthor() throws Exception {
    ParsedName n = new ParsedName();
    n.setType(NameType.INFORMAL);
    n.setGenus("Navicula");
    n.setInfraspecificEpithet("fasciata");
    n.setRank(Rank.VARIETY);
    n.setCombinationAuthorship(Authorship.authors("Grunow"));
    assertEquals("Navicula var. fasciata Grunow", NameFormatter.canonicalComplete(n));
    // an indetermined variety still drops it
    n.setInfraspecificEpithet(null);
    assertEquals("Navicula var.", NameFormatter.canonicalComplete(n));
  }
  
  @Test
  public void testBuildName() throws Exception {
    pn.setUninomial("Pseudomonas");
    assertName("Pseudomonas");
    assertHtml("<i>Pseudomonas</i>");
    
    pn.setUninomial(null);
    pn.setGenus("Pseudomonas");
    pn.setSpecificEpithet("syringae");
    assertName("Pseudomonas syringae");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i>");

    pn.setCombinationAuthorship(Authorship.authors("Van Hall"));
    assertName("Pseudomonas syringae", "Pseudomonas syringae Van Hall");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> Van Hall");
    
    pn.getCombinationAuthorship().setYear("1904");
    assertName("Pseudomonas syringae", "Pseudomonas syringae Van Hall, 1904");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> Van Hall, 1904");

    pn.setBasionymAuthorship(Authorship.authors("Carl."));
    assertName("Pseudomonas syringae", "Pseudomonas syringae (Carl.) Van Hall, 1904");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> (Carl.) Van Hall, 1904");
    
    pn.setRank(Rank.PATHOVAR);
    pn.setInfraspecificEpithet("aceris");
    pn.getBasionymAuthorship().getAuthors().clear();
    assertName("Pseudomonas syringae aceris", "Pseudomonas syringae pv. aceris Van Hall, 1904");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> pv. <i>aceris</i> Van Hall, 1904");
    
    pn.setPhrase("CFBP 2339");
    assertName("Pseudomonas syringae aceris", "Pseudomonas syringae pv. aceris Van Hall, 1904 CFBP 2339");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> pv. <i>aceris</i> Van Hall, 1904 CFBP 2339");
    
    pn.getCombinationAuthorship().setYear(null);
    pn.getCombinationAuthorship().getAuthors().clear();
    assertName("Pseudomonas syringae aceris", "Pseudomonas syringae pv. aceris CFBP 2339");
    
    pn.setTaxonomicNote("tax note");
    assertHtml("<i>Pseudomonas</i> <i>syringae</i> pv. <i>aceris</i> CFBP 2339 tax note");
    
    pn = new ParsedName();
    pn.setGenus("Abax");
    pn.setSpecificEpithet("carinatus");
    pn.setInfraspecificEpithet("carinatus");
    pn.setBasionymAuthorship(Authorship.yearAuthors("1812", "Duftschmid"));
    // Autonym authorship is the species author and is no longer suppressed (ICN/ICZN).
    // With no botanical code set this zoological-style autonym cites the author at the end.
    pn.setRank(Rank.UNRANKED);
    assertName("Abax carinatus carinatus", "Abax carinatus carinatus (Duftschmid, 1812)");

    pn.setRank(null);
    assertName("Abax carinatus carinatus", "Abax carinatus carinatus (Duftschmid, 1812)");

    pn.setInfraspecificEpithet("urinatus");
    assertName("Abax carinatus urinatus", "Abax carinatus urinatus (Duftschmid, 1812)");
    
    pn.setRank(null);
    assertName("Abax carinatus urinatus", "Abax carinatus urinatus (Duftschmid, 1812)");
    
    pn.setRank(Rank.SUBSPECIES);
    assertName("Abax carinatus urinatus", "Abax carinatus subsp. urinatus (Duftschmid, 1812)");

    // Botanical: subsp. rank marker shown; the basionym year is kept now that botanical
    // names render the year when one is present (ICN doesn't forbid it).
    pn.setCode(NomCode.BOTANICAL);
    assertName("Abax carinatus urinatus", "Abax carinatus subsp. urinatus (Duftschmid, 1812)");
    
    
    pn = new ParsedName();
    pn.setGenus("Polypodium");
    pn.setSpecificEpithet("vulgare");
    pn.setInfraspecificEpithet("mantoniae");
    pn.setBasionymAuthorship(Authorship.authors("Rothm."));
    pn.setCombinationAuthorship(Authorship.authors("Schidlay"));
    pn.setRank(Rank.SUBSPECIES);
    pn.setNotho(NamePart.INFRASPECIFIC);
    assertName(
        "Polypodium vulgare mantoniae",
        "Polypodium vulgare nothosubsp. mantoniae (Rothm.) Schidlay",
        "Polypodium vulgare nothosubsp. mantoniae (Rothm.) Schidlay");
  }


  @Test
  public void testHybridFormula() throws Exception {
    // Ophrys × varvarae Faller & Kreutz — genus and epithet italicised,
    // the hybrid marker and authorship are not.
    pn.setGenus("Ophrys");
    pn.setSpecificEpithet("varvarae");
    pn.setNotho(NamePart.SPECIFIC);
    pn.setCombinationAuthorship(Authorship.authors("Faller", "Kreutz"));

    assertEquals("Ophrys × varvarae Faller & Kreutz", NameFormatter.canonicalComplete(pn));
    assertEquals("<i>Ophrys</i> × <i>varvarae</i> Faller & Kreutz", NameFormatter.canonicalCompleteHtml(pn));
  }

  @Test
  public void testPhraseName() throws Exception {
    pn.setGenus("Acacia");
    pn.setRank(Rank.SPECIES);
    pn.setPhrase("Bigge Island (A.A. Mitchell 3436)");
    pn.setType(NameType.INFORMAL);

    assertEquals("Acacia sp. Bigge Island (A.A. Mitchell 3436)", NameFormatter.canonical(pn));
    assertEquals("Acacia", NameFormatter.canonicalMinimal(pn));
    assertEquals("Acacia sp. Bigge Island (A.A. Mitchell 3436)", NameFormatter.canonicalWithoutAuthorship(pn));
    assertEquals("<i>Acacia</i> sp. Bigge Island (A.A. Mitchell 3436)", NameFormatter.canonicalCompleteHtml(pn));
  }

  private Authorship authorship(String year, String... authors) {
    Authorship a = new Authorship();
    a.setYear(year);
    if (authors != null) {
      a.setAuthors(new ArrayList<>(Arrays.asList(authors)));
    }
    return a;
  }
  
  /**
   * Of the zoological ranks only a subgenus goes in brackets.
   */
  @Test
  public void zoologicalInfragenus() {
    pn.setGenus("Mus");
    pn.setInfragenericEpithet("Musculi");
    pn.setRank(Rank.INFRAGENUS);
    pn.setCode(NomCode.ZOOLOGICAL);
    assertName("Musculi", "Mus infrag. Musculi");
  }

  /**
   * The rank of a cultivar is that of its own epithet.
   */
  @Test
  public void cultivarOfInfraspecific() {
    pn.setGenus("Gallus");
    pn.setSpecificEpithet("gallus");
    pn.setInfraspecificEpithet("domesticus");
    pn.setCultivarEpithet("Leghorn");
    pn.setRank(Rank.CULTIVAR);
    pn.setCode(NomCode.CULTIVARS);
    assertEquals("Gallus gallus domesticus 'Leghorn'", NameFormatter.canonical(pn));
  }

  /**
   * A qualified uninomial and subgenus say so, but not in the minimal name.
   */
  @Test
  public void qualifiedUninomialAndSubgenus() {
    pn.setUninomial("Craticula");
    pn.setType(NameType.INFORMAL);
    pn.setEpithetQualifier(NamePart.GENERIC, "cf.");
    assertName("Craticula", "cf. Craticula");

    pn = new ParsedName();
    pn.setGenus("Glenea");
    pn.setInfragenericEpithet("Macroglenea");
    pn.setSpecificEpithet("anulicornis");
    pn.setRank(Rank.SPECIES);
    pn.setType(NameType.INFORMAL);
    pn.setEpithetQualifier(NamePart.INFRAGENERIC, "cf.");
    assertName("Glenea anulicornis", "Glenea anulicornis", "Glenea (cf. Macroglenea) anulicornis");
  }

  private void assertNameNull() {
    assertName(null, null, null);
  }
  
  /**
   * assert all build name methods return the same string
   */
  private void assertName(String name) {
    assertName(name, name, name);
  }
  
  private void assertHtml(String html) {
    assertEquals("wrong html name", html, NameFormatter.canonicalCompleteHtml(pn));
  }
  
  /**
   * assert a minimal trinomen and a canonical & complete name being the same string
   */
  private void assertName(String trinomen, String canonical) {
    assertName(trinomen, canonical, canonical);
  }
  
  private void assertName(String trinomen, String canonical, String complete) {
    assertEquals("wrong trinomen", trinomen, NameFormatter.canonicalMinimal(pn));
    assertEquals("wrong canonical", canonical, NameFormatter.canonical(pn));
    assertEquals("wrong canonicalComplete", complete, NameFormatter.canonicalComplete(pn));
  }
}