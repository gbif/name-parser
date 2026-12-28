package org.gbif.nameparser.api;

/**
 * Standard warning strings as used by the parser
 */
public class Warnings {
  public static final String NULL_EPITHET = "epithet with literal value null";
  public static final String HOMOGLYHPS = "homoglyphs replaced";
  public static final String UNUSUAL_CHARACTERS = "unusual characters";
  public static final String SUBSPECIES_ASSIGNED = "Name was considered species but contains infraspecific epithet";
  public static final String LC_MONOMIAL = "lower case monomial match";
  public static final String INDETERMINED = "indetermined name missing its terminal epithet";
  public static final String HIGHER_RANK_BINOMIAL = "binomial with rank higher than species aggregate";
  public static final String QUESTION_MARKS_REMOVED = "question marks removed";
  public static final String REPL_ENCLOSING_QUOTE = "removed enclosing quotes";
  public static final String MISSING_GENUS = "epithet without genus";
  public static final String DOUBTFUL_GENUS = "genus quoted or in square brackets";
  public static final String RANK_MISMATCH = "rank does not fit the parsed name";
  public static final String CODE_MISMATCH = "nomenclatural code does not fit the parsed name";
  public static final String HTML_ENTITIES = "html entities unescaped";
  public static final String XML_TAGS = "xml tags removed";
  public static final String BLACKLISTED_EPITHET = "blacklisted epithet used";
  public static final String NOMENCLATURAL_REFERENCE = "nomenclatural reference removed";
  public static final String AUTHORSHIP_REMOVED = "authorship placeholder removed";
  public static final String YEAR_INTERPRETED = "authorship year was extract but originally was a year range or other form of year";
  public static final String UNLIKELY_YEAR = "unlikely authorship year";
  public static final String UNCERTAIN_AUTHORSHIP = "authorship marked as uncertain";
  public static final String QUADRINOMIAL = "name was quadrinomial";
  public static final String ABBREVIATED_GENUS = "abbreviated genus name";
  public static final String ABBREVIATED_SUBGENUS = "abbreviated subgenus name";
  public static final String REMOVED_PREFIX = "Removed: ";
  public static final String LONG_NAME = "unusually long name";
  /**
   * An author with a digit in it, left when no code or year could be told from it: Aus bus Smith2, 1900
   */
  public static final String AUTHOR_WITH_NUMBER = "author with attached number";
  /**
   * A separately supplied authorship differs from the one in the name string beyond holding less of it.
   */
  public static final String AUTHORSHIP_CONFLICT = "separate authorship differs from the name string's";
  /**
   * A species epithet written with a capital, as Linnaeus did (Ovis Aries), was put in lower case.
   */
  public static final String CAPITALISED_EPITHET = "capitalised epithet put in lower case";
  /**
   * A genus or epithet of a single letter, a designation or a broken record: M mus, Polypedates leucomystax b
   */
  public static final String SINGLE_LETTER = "single letter genus or epithet";
  /**
   * A genus or uninomial holding a digit or a character no scientific name uses: Imsh8ia aleurites
   */
  public static final String UNUSUAL_GENUS = "genus or uninomial with digit or unusual character";
  /**
   * An infrageneric, specific or infraspecific epithet holding a digit or a character no scientific name uses:
   * Imshia aleu3ites, Ephedra przewalskiiß
   */
  public static final String UNUSUAL_EPITHET = "epithet with digit or unusual character";
  /**
   * The rank marker told a taxon that reproduces asexually, by apomixis: Taraxacum agamosp. alatum,
   * Rubus fruticosus agamovar. graecensis. The rank is that of the plain marker.
   */
  public static final String AGAMO_MARKER = "apomictic rank marker removed";
  /**
   * The species was marked as a microspecies, a narrow one that is most often, but not always, apomictic:
   * Taraxacum microsp. alatum
   */
  public static final String MICROSPECIES_MARKER = "microspecies marker removed";

  private Warnings() {
  }
}
