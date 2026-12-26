package org.gbif.nameparser.util;

import org.gbif.nameparser.api.*;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 *
 */
public class NameFormatter {
  public static final char HYBRID_MARKER = '×';
  /** The plus sign before the genus of a graft-chimaera, {@code + Crataegomespilus}. */
  public static final char GRAFT_MARKER = '+';
  private static final String NOTHO_PREFIX = "notho";
  /**
   * The Prokaryotic Code abbreviates subgenus "subgen." (Rules 10c, 34c), where the rank's own marker
   * is the botanical "subg.".
   */
  private static final String BACTERIAL_SUBGENUS_MARKER = "subgen.";
  private static final String ET_AL = "et al.";

  private static final String ITALICS_OPEN = "<i>";
  private static final String ITALICS_CLOSE = "</i>";
  private static final Pattern AL = Pattern.compile("^al\\.?$");

  private NameFormatter() {
  
  }
  
  /**
   * A full scientific name with authorship from the individual properties in its canonical form.
   * Autonym authorship is the species author and is placed per the nomenclatural code: after
   * the species epithet for botany (ICN Art. 22.1/26.1), at the very end for zoology (ICZN).
   * Subspecies use the subsp rank marker unless a name is assigned to the zoological code.
   */
  public static String canonical(ParsedName n) {
    return buildName(n, true, true, true, true, false, false, false, true, true, false,  false, true, true, true, false, false);
  }

  /**
   * A full scientific name just as canonicalName, but without any authorship.
   */
  public static String canonicalWithoutAuthorship(ParsedName n) {
    return buildName(n, true, true, false, true, false, false, false, true, true, false,  false, true, true, true, false, false);
  }

  /**
   * A minimal canonical name with nothing else but the 3 main name parts (genus, species, infraspecific).
   * No rank or hybrid markers and no authorship, cultivar or strain information is rendered.
   * Infrageneric names are represented without a leading genus.
   * Unicode characters will be replaced by their matching ASCII characters.
   * <p/>
   * For example:
   * Abies alba
   * Abies alba alpina
   * Bracteata
   */
  public static String canonicalMinimal(ParsedName n) {
    return buildName(n, false, false, false, false, false, true, true, false, false, false,  false, false, false, false, false, false);
  }

  /**
   * Assembles a full name with all details including non code compliant, informal remarks.
   */
  public static String canonicalComplete(ParsedName n) {
    return buildName(n, true, true, true, true, true, true, false, true, true, true,  true, true, true, true, true, false);
  }

  /**
   * Assembles a full name with all details including non code compliant, informal remarks and html markup.
   */
  public static String canonicalCompleteHtml(ParsedName n) {
    return buildName(n, true, true, true, true, true, true, false, true, true, true,  true, true, true, true, true, true);
  }

  /**
   * The canonical form of any {@link ParseResult}: the {@link ParsedName} for a
   * {@link ParseResult.Parsed} and the verbatim input for an {@link ParseResult.Unparsable} (which has no
   * structured form to render).
   */
  public static String canonical(ParseResult result) {
    if (result instanceof ParseResult.Parsed parsed) {
      return canonical(parsed.name());
    } else if (result instanceof ParseResult.Unparsable unparsable) {
      return unparsable.name();
    }
    throw new IllegalArgumentException("Unknown ParseResult variant: " + result);
  }

  /**
   * The complete canonical form of any {@link ParseResult}: {@link #canonicalComplete(ParsedName)} for a
   * {@link ParseResult.Parsed} and the verbatim input for an {@link ParseResult.Unparsable} (which has no
   * structured form to render).
   */
  public static String canonicalComplete(ParseResult result) {
    if (result instanceof ParseResult.Parsed parsed) {
      return canonicalComplete(parsed.name());
    } else if (result instanceof ParseResult.Unparsable unparsable) {
      return unparsable.name();
    }
    throw new IllegalArgumentException("Unknown ParseResult variant: " + result);
  }

  /**
   * The full concatenated authorship for parsed names including the sanctioning author.
   */
  public static String authorshipComplete(ParsedAuthorship n, NomCode code) {
    StringBuilder sb = new StringBuilder();
    appendAuthorship(sb, n, true, code);
    return sb.length() == 0 ? null : sb.toString();
  }

  public static String authorshipComplete(ParsedName n) {
    return authorshipComplete(n, n.getCode());
  }
  /**
   * Renders the authors of an authorship including ex authors, optionally with the year included.
   */
  public static String authorString(Authorship authors, boolean inclYear, NomCode code) {
    StringBuilder sb = new StringBuilder();
    appendAuthorship(sb, authors, inclYear, code);
    return sb.length() == 0 ? null : sb.toString();
  }
  
  private static boolean hasNotho(ParsedName n, NamePart part) {
    return n.getNotho() != null && n.getNotho().contains(part);
  }

  private static void openItalics(StringBuilder sb) {
    sb.append(ITALICS_OPEN);
  }
  
  private static void closeItalics(StringBuilder sb) {
    sb.append(ITALICS_CLOSE);
  }
  
  private static void appendInItalics(StringBuilder sb, String x, boolean html) {
    if (html) {
      sb.append(ITALICS_OPEN)
          .append(x)
          .append(ITALICS_CLOSE);
      
    } else {
      sb.append(x);
    }
  }
  
  /**
   * build a name controlling all available flags for name parts to be included in the resulting name.
   *
   * @param hybridMarker         include the hybrid marker with the name if existing
   * @param rankMarker           include the infraspecific or infrageneric rank marker with the name if existing
   * @param authorship           include the names authorship (authorteam and year)
   * @param genusForinfrageneric show the genus for infrageneric names
   * @param infrageneric         include the infrageneric name in brackets for species or infraspecies
   * @param decomposition        decompose unicode ligatures into their corresponding ascii ones, e.g. æ beomes ae
   * @param asciiOnly            transform unicode letters into their corresponding ascii ones, e.g. ø beomes o and ü u
   * @param showQualifier        if true include the epithet qualifiers
   * @param showIndet            if true include the rank marker for incomplete determinations, for example Puma spec.
   * @param nomNote              include nomenclatural notes
   * @param showSensu            include the taxonomic (sensu / sec.) note
   * @param showCultivar         include the cultivar epithet, group or grex
   * @param showPhrase           include the phrase-name designation
   * @param showStrain           include the strain / phrase suffix for non phrase names
   * @param showExtraAuthorship  render the genus author of an infrageneric name and the
   *                             species author of a below-species name (e.g.
   *                             {@code Cordia (Adans.) Kuntze sect. Salimori},
   *                             {@code Acer campestre L. 'Elsrijk' Broerse})
   * @param html                 add html markup
   */
  public static String buildName(ParsedName n,
                                 boolean hybridMarker,
                                 boolean rankMarker,
                                 boolean authorship,
                                 boolean genusForinfrageneric,
                                 boolean infrageneric,
                                 boolean decomposition,
                                 boolean asciiOnly,
                                 boolean showQualifier,
                                 boolean showIndet,
                                 boolean nomNote,
                                 boolean showSensu,
                                 boolean showCultivar,
                                 boolean showPhrase,
                                 boolean showStrain,
                                 boolean showExtraAuthorship,
                                 boolean html
  ) {
    StringBuilder sb = new StringBuilder();

    boolean candidateItalics = false;
    if (n.isCandidatus()) {
      sb.append("\"");
      if (html) {
        openItalics(sb);
        candidateItalics = true;
        // we turn off html here cause the entire name should be in italics!
        html = false;
      }
      sb.append("Candidatus ");
    }
    
    if (n.getUninomial() != null) {
      // higher rank names being just a uninomial! In doubt it says so, "cf. Craticula"
      appendQualifier(sb, n, NamePart.GENERIC, showQualifier);
      if (hybridMarker && n.isGraftChimaera()) {
        sb.append(GRAFT_MARKER)
            .append(" ");
      } else if (hybridMarker && hasNotho(n, NamePart.GENERIC)) {
        sb.append(HYBRID_MARKER)
            .append(" ");
      }
      appendInItalics(sb, n.getUninomial(), html);
      
    } else {
      // bi- or trinomials or infrageneric names
      if (n.getInfragenericEpithet() != null) {
        if ((isUnknown(n.getRank()) && n.getSpecificEpithet() == null) || (n.getRank() != null && n.getRank().isInfragenericStrictly())) {
          boolean showInfraGen = true;
          // the infrageneric is the terminal rank. Always show it and wrap it with its genus if requested
          if (n.getGenus() != null && genusForinfrageneric) {
            appendGenus(sb, n, hybridMarker, showQualifier, html);
            // The genus author of an infrageneric name sits between the genus and the rank
            // marker ("Cordia (Adans.) Kuntze sect. Salimori").
            if (showExtraAuthorship && n.hasGenericAuthorship()) {
              sb.append(' ');
              appendAuthorship(sb, n.getGenericAuthorship(), true, n.getCode());
            }
            sb.append(" ");
            // Only a subgenus and an unranked infrageneric go in brackets, with no marker:
            // "infragen." is no marker anyone writes ("Calathus (Lindrothius) Kurnakov, 1961",
            // "Agaricus (Hypholoma) Fr."). A subgenus only when zoological: of no code it keeps the
            // marker it was written with, as a botanical one must (ICN Art. 21.1). Every other rank
            // shows its marker ("Achillea sect. Ptarmica").
            if (n.getRank() == Rank.INFRAGENERIC_NAME
                || (n.getRank() == Rank.SUBGENUS && n.getCode() == NomCode.ZOOLOGICAL)) {
              sb.append("(");
              appendQualifier(sb, n, NamePart.INFRAGENERIC, showQualifier);
              if (hybridMarker && hasNotho(n, NamePart.INFRAGENERIC)) {
                sb.append(HYBRID_MARKER)
                    .append(' ');
              }
              appendInItalics(sb, n.getInfragenericEpithet(), html);
              sb.append(")");
              showInfraGen = false;
            }
          }
          if (showInfraGen) {
            if (rankMarker) {
              // If we know the rank we use explicit rank markers
              // this is how botanical infrageneric names are formed, see http://www.iapt-taxon.org/nomen/main.php?page=art21
              boolean notho = hybridMarker && hasNotho(n, NamePart.INFRAGENERIC);
              if (n.getRank() == Rank.SUBGENUS && n.getCode() == NomCode.BACTERIAL) {
                if (notho) {
                  sb.append(NOTHO_PREFIX);
                }
                sb.append(BACTERIAL_SUBGENUS_MARKER).append(' ');
              } else if (appendRankMarker(sb, n.getRank(), notho)) {
                sb.append(' ');
              }
            }
            appendQualifier(sb, n, NamePart.INFRAGENERIC, showQualifier);
            appendInItalics(sb, n.getInfragenericEpithet(), html);
          }
          
        } else {
          if (n.getGenus() != null) {
            appendGenus(sb, n, hybridMarker, showQualifier, html);
          }
          if (infrageneric) {
            // additional subgenus shown for binomial. Always shown in brackets, with its marker in
            // bacteriology (Prokaryotic Code Rule 10c)
            sb.append(" (");
            if (n.getCode() == NomCode.BACTERIAL) {
              sb.append(BACTERIAL_SUBGENUS_MARKER).append(' ');
            }
            appendQualifier(sb, n, NamePart.INFRAGENERIC, showQualifier);
            appendInItalics(sb, n.getInfragenericEpithet(), html);
            sb.append(")");
          }
        }
        
      } else if (n.getGenus() != null) {
        appendGenus(sb, n, hybridMarker, showQualifier, html);
      }
      
      if (n.getSpecificEpithet() == null) {
        if ((showIndet && n.getGenus() != null && n.getCultivarEpithet() == null) || (showPhrase && n.isPhraseName())) {
          if (n.getRank() != null && n.getRank().isSpeciesOrBelow()) {
            // no species epithet given, indetermined!
            if (n.getRank().isInfraspecific()) {
              // maybe we have an infraspecific epithet? force to show the rank marker - unless the
              // phrase already spells that marker out ("strain T101"), which would double it
              if (!phraseLeadsWithRankMarker(n)) {
                appendInfraspecific(sb, n, hybridMarker, showQualifier, rankMarker, true, html);
              }
            } else if (!phraseLeadsWithSpeciesMarker(n)) {
              // Skip the synthetic "sp." when an informal phrase already spells out the
              // species marker verbatim ("Allium species 1") — the phrase carries it.
              sb.append(" ");
              sb.append(n.getRank().getMarker());
            }
            // An infraspecific epithet under a bare genus ("Navicula var. fasciata Grunow") is no
            // indetermined name: its author stays.
            if (n.getInfraspecificEpithet() == null) {
              authorship = false;
            }
          }
        } else if (n.getInfraspecificEpithet() != null) {
          appendInfraspecific(sb, n, hybridMarker, showQualifier, rankMarker, false, html);
        }
        
      } else {
        // species part
        sb.append(' ');
        appendQualifier(sb, n, NamePart.SPECIFIC, showQualifier);
        if (hybridMarker && hasNotho(n, NamePart.SPECIFIC)) {
          sb.append(HYBRID_MARKER)
              .append(" ");
        }
        appendInItalics(sb, n.getSpecificEpithet(), html);
        // The species author of a below-species name (cultivar / trinomial) sits right after
        // the species epithet ("Acer campestre L. 'Elsrijk' Broerse").
        if (showExtraAuthorship && n.hasSpecificAuthorship()) {
          sb.append(' ');
          appendAuthorship(sb, n.getSpecificAuthorship(), true, n.getCode());
        }

        if (n.getInfraspecificEpithet() == null) {
          // Indetermined infraspecies? Only show indet cultivar marker if no cultivar epithet exists
          if (showIndet
              && n.getRank() != null
              && n.getRank().isInfraspecific()
              && (NomCode.CULTIVARS != n.getRank().isRestrictedToCode() || n.getCultivarEpithet() == null)
          ) {
            // no infraspecific epitheton given, but rank below species. Indetermined!
            // use ssp. for subspecies in case of indetermined names. Not when the phrase spells
            // the marker out already, as alternatives do: "Sylvia cantillans subsp. inornata/iberiae"
            if (phraseLeadsWithRankMarker(n)) {
              // the phrase follows with its own spelling of the marker
            } else if (n.getRank() == Rank.SUBSPECIES) {
              sb.append(" ssp.");
            } else {
              sb.append(' ');
              sb.append(n.getRank().getMarker());
            }
            authorship = false;
          }
          
        } else {
          // Autonym authorship placement follows the codes. The autonym's final epithet
          // never carries an author of its own; the author shown is the species author.
          //   ICN Art. 22.1/26.1 (botany): cite it right after the species epithet —
          //     "Acer rubrum L. var. rubrum", "Trimezia spathata (Klatt) Baker subsp. spathata".
          //   ICZN (zoology): cite it at the very end of the trinomen —
          //     "Vulpes vulpes vulpes Linnaeus, 1758".
          // Only an explicit botanical code triggers the after-species placement; zoological
          // and unknown-code autonyms keep the author in its default end position below.
          if (n.isAutonym() && NomCode.BOTANICAL == n.getCode()) {
            if (authorship && n.hasAuthorship()) {
              sb.append(' ');
              appendAuthorship(sb, n, true, n.getCode());
            }
            authorship = false;
          }
          // infraspecific part
          appendInfraspecific(sb, n, hybridMarker, showQualifier, rankMarker, false, html);
        }
      }
    }
    
    // closing quotes for Candidatus names
    if (n.isCandidatus()) {
      if (candidateItalics) {
        closeItalics(sb);
      }
      sb.append("\"");
    }
    
    // uninomial, genus, infragen, species or infraspecies authorship. For a cultivar the
    // name's authorship IS the cultivar author, which is rendered AFTER the cultivar epithet
    // below ("Acer campestre 'Elsrijk' Broerse"), so it is suppressed here.
    boolean cultivarShown = showCultivar && n.getCultivarEpithet() != null;
    if (authorship && n.hasAuthorship() && !cultivarShown) {
      sb.append(" ");
      appendAuthorship(sb, n, true, n.getCode());
    }
    
    // add strain name (phrase names get special treatment)
    if (showStrain && n.getPhrase() != null && !n.isPhraseName()) {
      sb.append(" ")
          .append(n.getPhrase());
    }
    
    // add cultivar name
    if (showCultivar && n.getCultivarEpithet() != null) {
      if (Rank.CULTIVAR_GROUP == n.getRank()) {
        sb.append(" ")
            .append(n.getCultivarEpithet())
            .append(" Group");
        
      } else if (Rank.GREX == n.getRank()) {
        sb.append(" ")
            .append(n.getCultivarEpithet())
            .append(" gx");
        
      } else {
        sb.append(" '")
            .append(n.getCultivarEpithet())
            .append("'");
      }
      // The cultivar author follows the cultivar epithet ("Acer campestre 'Elsrijk' Broerse").
      if (authorship && n.hasAuthorship()) {
        sb.append(" ");
        appendAuthorship(sb, n, true, n.getCode());
      }
    }

    // Add phrase name. Phrase values may include a trailing author span after the
    // collector parenthesised reference ("Sandheath (D.Murfet 3190) R.J.Bates"); for
    // canonical rendering we drop that author-shaped tail so the output stays clean
    // while the stored phrase keeps the full annotation. A non-author suffix (e.g.
    // "NT Herbarium") is kept intact.
    if (showPhrase && n.isPhraseName()) {
      String phrase = n.getPhrase();
      int lastClose = phrase.lastIndexOf(')');
      if (lastClose >= 0 && lastClose < phrase.length() - 1) {
        String tail = phrase.substring(lastClose + 1).trim();
        // Author-shaped tail: initials with dots (e.g. "R.J.Bates", "C.E.M.Bicudo").
        if (tail.matches("(?U)[\\p{Lu}](?:\\.[\\p{Lu}])*\\..+")) {
          phrase = phrase.substring(0, lastClose + 1);
        }
      }
      appendIfNotEmpty(sb, " ").append(phrase);
    }
    
    // add sensu/sec reference
    if (showSensu && n.getTaxonomicNote() != null) {
      appendIfNotEmpty(sb, " ")
          .append(n.getTaxonomicNote());
    }
    
    // add nom status
    if (nomNote && n.getNomenclaturalNote() != null) {
      appendIfNotEmpty(sb, ", ")
          .append(n.getNomenclaturalNote());
    }
    
    // final char transformations
    String name = sb.toString().trim();
    if (decomposition) {
      name = UnicodeUtils.decompose(name);
    }
    if (asciiOnly) {
      name = UnicodeUtils.foldToAscii(name);
    }
    name = name.trim();
    return name.isEmpty() ? null : name;
  }
  
  private static StringBuilder appendInfraspecific(StringBuilder sb, ParsedName n, boolean hybridMarker, boolean showQualifier, boolean rankMarker, boolean forceRankMarker, boolean html) {
    // infraspecific part
    sb.append(' ');
    appendQualifier(sb, n, NamePart.INFRASPECIFIC, showQualifier);
    if (hybridMarker && hasNotho(n, NamePart.INFRASPECIFIC)) {
      if (rankMarker && n.getRank() != null && isInfraspecificMarker(n.getRank())) {
        sb.append("notho");
      } else {
        // without the space: "Pyrocrataegus willei × libidi" would be a hybrid formula
        sb.append(HYBRID_MARKER);
      }
    }
    // Render the infraspecific rank marker. Other ranks always show it; the subspecies
    // marker is hidden only for zoological names (ICZN trinomials carry no marker), so a
    // subspecies with no code — or any non-zoological code — keeps its "subsp." marker.
    // The rank of a cultivar is that of its own epithet, not of the infraspecific one before it:
    // "Gallus gallus domesticus 'Leghorn'".
    boolean ofCultivar = n.getCultivarEpithet() != null && n.getRank() != null
        && n.getRank().isRestrictedToCode() == NomCode.CULTIVARS;
    if (forceRankMarker || rankMarker && !ofCultivar && (n.getCode() != NomCode.ZOOLOGICAL || Rank.SUBSPECIES != n.getRank() || n.isHybridName())) {
      if (appendRankMarker(sb, n.getRank(), NameFormatter::isInfraspecificMarker, false) && n.getInfraspecificEpithet() != null) {
        sb.append(' ');
      }
    }
    if (n.getInfraspecificEpithet() != null) {
      appendInItalics(sb, n.getInfraspecificEpithet(), html);
    }
    return sb;
  }
  
  private static StringBuilder appendIfNotEmpty(StringBuilder sb, String toAppend) {
    if (sb.length() > 0) {
      sb.append(toAppend);
    }
    return sb;
  }
  
  // Informal phrase that already spells out the species marker as a leading word
  // ("species 1") — the verbatim phrase carries the marker, so the formatter must not
  // also synthesise an "sp." marker (which would yield "Genus sp. species 1").
  // Also the underscore-glued designations ("n_sp_NIWA_SO254", "sp_JAVA", "n_gen n_sp_…"),
  // the open-nomenclature qualifiers standing for the marker ("Formicidae cf.",
  // "Acroceridae aff. Terphis sp. SLW-2002") and the generic organism labels opening the
  // phrase of an unnamed species ("Holophagaceae bacterium UBA692", "Wolbachia endosymbiont
  // of Leptogenys gracilis"), as the Rust engine's formatter reads them. Also the new-species
  // markers "n. sp." and "nsp", the unnamed genus of "Carabidae gen. sp.", the aggregate marker of
  // "Acalitus agg. brevitarsus/phyllereus", a marker glued to its number, "Dynestinae sp2", and the
  // dotless "n sp" of "Aus n sp 1".
  private static final Pattern PHRASE_SPECIES_MARKER = Pattern.compile(
      "^(?:(?:spp?|spec)\\d"
          + "|(?:species|spec|spp|sp|nsp|agg|n\\.?\\s*sp\\d*|cf|aff|nr|near|[a-z]*(?:bacteri(?:um|a)|archae(?:on|a|ote)|symbionts?))\\b"
          + "|(?:n_)?sp(?:ec)?_|n_gen\\b|gen(?:\\.|\\s)).*",
      Pattern.CASE_INSENSITIVE);
  // A "sp." or "spp." word further on in the phrase: the phrase of "Prionospio iberian canyons
  // sp. c" holds the words before its marker, which rendered "Prionospio sp. iberian canyons sp. c".
  private static final Pattern PHRASE_INNER_SPP_MARKER = Pattern.compile(
      "(?:^|\\s)spp?\\.?(?:\\s|$)", Pattern.CASE_INSENSITIVE);

  private static boolean phraseLeadsWithSpeciesMarker(ParsedName n) {
    if (!n.isPhraseName()) {
      return false;
    }
    String phrase = n.getPhrase().trim();
    return PHRASE_SPECIES_MARKER.matcher(phrase).matches() || PHRASE_INNER_SPP_MARKER.matcher(phrase).find();
  }

  /**
   * True when an informal phrase already opens with this name's own rank marker, in any spelling of
   * it: "sect. 1" on a section, "strain T101" on a strain, "var 3" on a variety, "ssp." or "subsp" on a
   * subspecies. Synthesising the marker from the rank as well would double it ("Trachelomonas strain
   * strain T101", "Sylvia cantillans ssp. subsp. inornata/iberiae"). Compared without trailing dots.
   */
  private static boolean phraseLeadsWithRankMarker(ParsedName n) {
    Rank rank = n.getRank();
    if (!n.isPhraseName() || rank == null || rank.getMarker() == null) {
      return false;
    }
    String lead = n.getPhrase().trim().split("\\s+", 2)[0].replaceAll("\\.+$", "");
    if (lead.equalsIgnoreCase(rank.getMarker().replaceAll("\\.+$", ""))) {
      return true;
    }
    return rank.isInfraspecific() && RankUtils.RANK_MARKER_MAP_INFRASPECIFIC.get(lead.toLowerCase()) == rank;
  }

  private static boolean isUnknown(Rank r) {
    return r == null || r.otherOrUnranked();
  }
  
  private static boolean isInfragenericMarker(Rank r) {
    return r != null && r.isInfrageneric() && !r.isUncomparable();
  }
  
  private static boolean isInfraspecificMarker(Rank r) {
    return r.isInfraspecific() && !r.isUncomparable();
  }
  
  /**
   * @return true if rank marker was added
   */
  private static boolean appendRankMarker(StringBuilder sb, Rank rank, boolean nothoPrefix) {
    return appendRankMarker(sb, rank, null, nothoPrefix);
  }
  
  /**
   * @return true if rank marker was added
   */
  private static boolean appendRankMarker(StringBuilder sb, Rank rank, Predicate<Rank> ifRank, boolean nothoPrefix) {
    if (rank != null
        && rank.getMarker() != null
        && (ifRank == null || ifRank.test(rank))
    ) {
      if (nothoPrefix) {
        sb.append(NOTHO_PREFIX);
      }
      sb.append(rank.getMarker());
      return true;
    }
    return false;
  }
  
  /**
   * Appends the qualifier of a name part and a space, if shown and there is one: Abies cf. alba.
   * The "?" of a doubted part is left out, the doubtful flag and the qualifier itself carry it:
   * "Metacnephia ? sommermanae" is rendered "Metacnephia sommermanae".
   */
  private static void appendQualifier(StringBuilder sb, ParsedName n, NamePart part, boolean showQualifier) {
    if (showQualifier && n.hasEpithetQualifier(part)) {
      String qualifier = n.getEpithetQualifier().get(part);
      if (!"?".equals(qualifier)) {
        sb.append(qualifier).append(" ");
      }
    }
  }

  private static StringBuilder appendGenus(StringBuilder sb, ParsedName n, boolean hybridMarker, boolean showQualifier, boolean html) {
    appendQualifier(sb, n, NamePart.GENERIC, showQualifier);
    if (hybridMarker && n.isGraftChimaera()) {
      sb.append(GRAFT_MARKER)
          .append(" ");
    } else if (hybridMarker && hasNotho(n, NamePart.GENERIC)) {
      sb.append(HYBRID_MARKER)
          .append(" ");
    }
    appendInItalics(sb, n.getGenus(), html);
    return sb;
  }

  /**
   * @param maxAuthors max length of authors to include. If exceeding et al. is to be inserted with just a single first author. NULL will use all authors
   * @return
   */
  private static String joinAuthors(List<String> authors, Integer maxAuthors) {
    if (maxAuthors != null && authors.size() > maxAuthors) {
      return authors.get(0) + " " + ET_AL;
      
    } else if (authors.size() > 1) {
      String end;
      if (AL.matcher(authors.get(authors.size() - 1)).find()) {
        end = " " + ET_AL;
      } else {
        end = " & " + authors.get(authors.size() - 1);
      }
      return String.join(", ", authors.subList(0, authors.size() - 1)) + end;
      
    } else {
      return String.join(", ", authors);
    }
  }

  /**
   * The author citation of an anonymous work without attributed authors: "anon." in the botanical codes, "Anon."
   * (ICZN Recommendation 51D) in all others and when the code is unknown.
   */
  public static String anonymousAuthor(NomCode code) {
    return code == NomCode.BOTANICAL || code == NomCode.CULTIVARS || code == NomCode.PHYTO ? "anon." : "Anon.";
  }

  /**
   * Renders the authorship with ex authors, in authors and year
   *
   * @param sb StringBuilder to append to
   */
  public static void appendAuthorship(StringBuilder sb, Authorship auth, boolean includeYear, NomCode code) {
    if (auth != null && auth.exists()) {
      boolean authorsAppended = false;
      // Botanical citations don't normally carry the author year, but the ICN doesn't
      // forbid it and some groups (e.g. Fungi) do include it. So whenever a year is
      // present we render it regardless of code; absence of a year keeps the usual
      // year-less botanical form.
      if (auth.hasExAuthors()) {
        sb.append(joinAuthors(auth.getExAuthors(), NomCode.BACTERIAL == code ? 2 : null));
        sb.append(" ex ");
        authorsAppended = true;
      }
      if (auth.isAnonymous()) {
        // attributed authors of an anonymous work go in square brackets (ICZN Recommendation 51D)
        if (auth.hasAuthors()) {
          sb.append('[');
          sb.append(joinAuthors(auth.getAuthors(), NomCode.BACTERIAL == code ? 2 : null));
          sb.append(']');
        } else {
          sb.append(anonymousAuthor(code));
        }
        authorsAppended = true;
      } else if (auth.hasAuthors()) {
        sb.append(joinAuthors(auth.getAuthors(), NomCode.BACTERIAL == code ? 2 : null));
        authorsAppended = true;
      }
      // the authors of the work the name was published in follow the authors and precede the year,
      // "Natterer in Kuhl, 1817" (ICN Art. 46.2, ICZN Recommendation 51E)
      if (authorsAppended && auth.hasInAuthors()) {
        sb.append(" in ");
        sb.append(joinAuthors(auth.getInAuthors(), NomCode.BACTERIAL == code ? 2 : null));
      }
      if (auth.getYear() != null && includeYear) {
        if (authorsAppended) {
          if (NomCode.BACTERIAL != code) {
            sb.append(',');
          }
          sb.append(' ');
        }
        // a year established from external evidence is cited in square brackets (ICZN Rec. 22A.2.3)
        if (auth.isBracketedYear()) {
          sb.append('[').append(auth.getYear()).append(']');
        } else {
          sb.append(auth.getYear());
        }
      }
      // Imprint year (ICZN Article 22) is part of the year rendering: it follows the nominal
      // year ("Storr, 1970 [1969]"), or the authors when there is no nominal year
      // ("Cabanis [1851]"). A basionym's imprint thus lands inside its brackets once the caller
      // wraps the parens ("(Peters, 1876 [1877])").
      if (includeYear && auth.hasImprintYear()) {
        sb.append(" [").append(auth.getImprintYear()).append(']');
      }
      // Render sanctioning author via colon, inside the brackets of a basionym:
      // https://www.iapt-taxon.org/nomen/pages/main/art_15.html, Recommendation 50E
      if (auth.hasSanctioningAuthor()) {
        sb.append(" : ");
        sb.append(auth.getSanctioningAuthor());
      }
    }
  }
  
  /**
   * Append a combined (basionym + combination) authorship. The imprint year (ICZN Article 22) is
   * rendered by {@link #appendAuthorship(StringBuilder, Authorship, boolean, NomCode)} as part of
   * each authorship's year, so a basionym's imprint lands inside its brackets
   * ("(Peters, 1876 [1877])") and a combination's follows it ("Storr, 1970 [1969]").
   */
  public static void appendAuthorship(StringBuilder sb, CombinedAuthorshipIF a, boolean includeYear, NomCode code) {
    final int origLength = sb.length();
    if (a.hasBasionymAuthorship()) {
      sb.append("(");
      appendAuthorship(sb, a.getBasionymAuthorship(), includeYear, code);
      sb.append(")");
    }
    if (a.hasCombinationAuthorship()) {
      if (origLength < sb.length()) {
        sb.append(" ");
      }
      appendAuthorship(sb, a.getCombinationAuthorship(), includeYear, code);
    }
  }
  
}
