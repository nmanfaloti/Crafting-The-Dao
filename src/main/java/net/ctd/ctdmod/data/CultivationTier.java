package net.ctd.ctdmod.data;

public enum CultivationTier
{
  //--------------------------------------------------------------------------------------
  // Niveaux de cultivation (ordre croissant)
  //--------------------------------------------------------------------------------------

  MORTAL_BODY(1, "Mortal Body", 0xFFF7FCFD),              // #F7FCFD
  BODY_REFINING(2, "Body Refining", 0xFFF7FCFD),          // #F7FCFD
  QI_GATHERING(3, "Qi Gathering", 0xFFF7FCFD),            // #F7FCFD
  FOUNDATION_ESTABLISHMENT(4, "Foundation Establishment", 0xFFE0F3F8), // #E0F3F8
  GOLDEN_CORE(5, "Golden Core", 0xFFE0F3F8),              // #E0F3F8
  NASCENT_SOUL(6, "Nascent Soul", 0xFFBAD9E9),            // #BAD9E9
  SOUL_FORMATION(7, "Soul Formation", 0xFFBAD9E9),        // #BAD9E9
  MAHAYANA(8, "Mahayana", 0xFFBAD9E9),                    // #BAD9E9
  GRAND_ASCENSION(9, "Grand Ascension", 0xFF70A6BA),      // #70A6BA
  TRIBULATION_TRANSCENDENCE(10, "Tribulation Transcendence", 0xFF70A6BA), // #70A6BA
  DAO_REFINEMENT(11, "Dao Refinement", 0xFF448AA3),       // #448AA3
  DAO_INTEGRATION(12, "Dao Integration", 0xFF2A788E),     // #2A788E
  DAO_FUSION(13, "Dao Fusion", 0xFF1F5F7A),               // #1F5F7A
  HEAVENLY_DAO(14, "Heavenly Dao", 0xFF0F3B59);           // #0F3B59

  //--------------------------------------------------------------------------------------
  // Attributs internes
  //--------------------------------------------------------------------------------------

  private final int level;
  private final String name;
  private final int color;

  private static final int NB_LVL = 14;


  private static final CultivationTier[] LEVEL_MAP = new CultivationTier[NB_LVL + 1]; // une case de plus pour indexer à partir de 1

  static 
  {
    for (CultivationTier tier : values())
      if (tier.level >= 0 && tier.level < LEVEL_MAP.length)
        LEVEL_MAP[tier.level] = tier;
  }
  //--------------------------------------------------------------------------------------
  // Constructeur
  //--------------------------------------------------------------------------------------

  CultivationTier(int level, String displayName, int argbColor)
  {
    this.level = level;
    this.name = displayName;
    this.color = argbColor;
  }

  //--------------------------------------------------------------------------------------
  // Accès public
  //--------------------------------------------------------------------------------------

  /**
   * Retourne le tier (1..14) correspondant à un niveau numérique 1..14.
   *
   * @param level niveau de tier demandé (1–14)
   * @return l’entrée de {@link CultivationTier} associée
   */
  public static CultivationTier getFromLevel(int level) {
    if (level < 1) return MORTAL_BODY;
    if (level > NB_LVL) return HEAVENLY_DAO;
    return LEVEL_MAP[level];
  }

  /**
   * Retourne l’index de tier (1..14) à partir du sous-niveau (1..56).
   * Sous-niveau 1–4 → tier 1, 5–8 → tier 2, etc.
   */
  public static int getTierIndexFromSublevel(int sublevel) {
    if (sublevel < 1) return 1;
    if (sublevel > CultivationSettings.MAX_SUBLEVEL) return NB_LVL;
    return 1 + (sublevel - 1) / CultivationSettings.PALIERS_PER_TIER;
  }

  /**
   * Retourne l’index de palier (1..4) à partir du sous-niveau (1..56).
   * 1 → Early, 2 → Mid, 3 → Late, 4 → Peak (répété par tier).
   */
  public static int getPalierIndexFromSublevel(int sublevel) {
    if (sublevel < 1) return 1;
    int n = CultivationSettings.PALIERS_PER_TIER;
    return 1 + (sublevel - 1) % n;
  }

  /** Noms des paliers, dans l’ordre. */
  private static final String[] PALIER_NAMES = { "Early", "Mid", "Late", "Peak" };

  /**
   * Retourne le nom d’affichage complet pour un sous-niveau (ex. "Late Mortal Body").
   *
   * @param sublevel sous-niveau 1..56
   * @return le palier suivi du nom du tier
   */
  public static String getDisplayNameForSublevel(int sublevel) {
    int tierIndex = getTierIndexFromSublevel(sublevel);
    int palierIndex = getPalierIndexFromSublevel(sublevel);
    CultivationTier tier = getFromLevel(tierIndex);
    return PALIER_NAMES[palierIndex - 1] + " " + tier.getName();
  }

  /** Numéro du royaume, de 1 à 14. */
  public int getLevel() {
    return this.level;
  }

  public int getColor() {
    return this.color;
  }

  public String getName() {
    return this.name;
  }
}
