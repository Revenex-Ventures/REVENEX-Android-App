package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Approved role panel palette.
 *
 * Colour carries a fixed meaning on every role:
 *  - signature yellow: something needs your name or your decision
 *  - coral: money
 *  - lavender: your staff
 *  - mint: handed off or done
 *
 * Additive only. Nothing here replaces a Scholaos token yet: screens adopt these
 * values as they are rebuilt, and the superseded tokens are retired once nothing
 * references them.
 */
object PanelColors {
  // Canvas and ink
  val Canvas = Color(0xFFFBF2E7)
  val Ink = Color(0xFF17161A)
  val CardWhite = Color(0xFFFFFDF9)
  val Hairline = Color(0xFFEFE5D6)
  val HairlineSoft = Color(0xFFF4EDE2)
  val Muted = Color(0xFF8A7E6E)
  val MutedSoft = Color(0xFFA99D8C)
  val MutedDeep = Color(0xFF6B6154)

  // Lavender: the student hero, and your staff everywhere else
  val Lavender = Color(0xFFC3B2FF)
  val LavenderBlob = Color(0xFFD2C5FF)
  val LavenderWash = Color(0xFFEDE4FF)
  val OnLavender = Color(0xFF241457)

  // Deep plum: the teacher hero
  val Plum = Color(0xFF4A2340)
  val PlumBlob = Color(0xFF5E3153)
  val Cream = Color(0xFFFFF3E4)

  // Signature yellow: needs your name
  val Yellow = Color(0xFFFFD84D)
  val YellowWash = Color(0xFFFFF4CF)
  val OnYellow = Color(0xFF4A3600)
  val OnYellowSoft = Color(0xFF7A5A00)

  // Mint: handed off or done
  val Mint = Color(0xFFA8E6C1)
  val MintBlob = Color(0xFFC6F0D8)
  val MintWash = Color(0xFFEAF7F0)
  val OnMint = Color(0xFF0F3B26)
  val OnMintSoft = Color(0xFF14543A)

  // Coral: money
  val Coral = Color(0xFFFFC0AE)
  val CoralWash = Color(0xFFFFDFD3)
  val OnCoral = Color(0xFF8C3418)
}

/** A subject's surface wash and its edge, so a card keeps its subject identity. */
data class SubjectTint(val wash: Color, val edge: Color)

/**
 * The six subject hues the panels use. Every value here comes from the approved
 * screens; nothing is derived at runtime.
 */
object PanelSubjects {
  private val Mathematics = SubjectTint(Color(0xFFE3D9FF), Color(0xFFC3B2FF))
  private val Physics = SubjectTint(Color(0xFFFFDFD3), Color(0xFFFFB7A1))
  private val Chemistry = SubjectTint(Color(0xFFFCE0EC), Color(0xFFF2AECB))
  private val Biology = SubjectTint(Color(0xFFD6F0EE), Color(0xFF96D6D1))
  private val EnglishLiterature = SubjectTint(Color(0xFFFBE6B8), Color(0xFFF5CF84))
  private val HindiLanguage = SubjectTint(Color(0xFFFFE5CC), Color(0xFFF5BC87))
  private val SocialStudies = SubjectTint(Color(0xFFD5F1E1), Color(0xFF98DFB5))
  private val ComputerScience = SubjectTint(Color(0xFFDCE9F8), Color(0xFFA0C4EB))
  private val PhysicalEducation = SubjectTint(Color(0xFFF1E2CB), Color(0xFFDCC39E))
  private val Neutral = SubjectTint(Color(0xFFF1EADF), Color(0xFFE2D7C5))

  fun of(subject: String): SubjectTint {
    val s = subject.trim().lowercase()
    return when {
      s.contains("math") -> Mathematics
      s.contains("chemistry") || s.contains("chem lab") || s == "chem" -> Chemistry
      s.contains("biology") || s.contains("bio lab") || s.contains("botany") || s.contains("zoology") -> Biology
      s.contains("physics") || (s.contains("science") && !s.contains("social") && !s.contains("computer")) -> Physics
      s.contains("hindi") || s.contains("sanskrit") || s.contains("marathi") || s.contains("regional") -> HindiLanguage
      s.contains("english") || s.contains("literature") || s.contains("language") -> EnglishLiterature
      s.contains("social") || s.contains("history") || s.contains("civics") || s.contains("geography") -> SocialStudies
      s.contains("computer") || s.contains("python") || s.contains("coding") || s.contains("it ") -> ComputerScience
      s.contains("physical education") || s.contains("sport") || s.contains("pe ") -> PhysicalEducation
      else -> Neutral
    }
  }
}

/** Geometry the approved screens are built on. */
object PanelDims {
  // The date strip: five dates in view, today centred and tallest.
  val capsuleWidth = 51.dp
  val capsulePitch = 69.dp
  val capsuleHeightSelected = 92.dp
  val capsuleHeightBeside = 80.dp
  val capsuleHeightOuter = 64.dp
  val capsuleRadius = 26.dp

  // The band's bottom edge: a parabolic sweep, deepest at the frame edges.
  val archSagitta = 34.dp
  val capsuleClearance = 17.dp

  // The hero's own corner radius, bottom only: full bleed off the top edge.
  val heroBottomRadius = 30.dp
}

/** Bundled Inter font family matching the approved pre-login patch. */
val PanelFontFamily = FontFamily(
  Font(R.font.inter_regular, FontWeight.Normal),
  Font(R.font.inter_medium, FontWeight.Medium),
  Font(R.font.inter_semibold, FontWeight.SemiBold),
  Font(R.font.inter_bold, FontWeight.Bold),
  Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

/** Light/dark semantic tokens for the approved role panels. */
data class PanelThemePalette(
  val isDark: Boolean,
  val canvas: Color,
  val ink: Color,
  val card: Color,
  val hairline: Color,
  val hairlineSoft: Color,
  val muted: Color,
  val mutedSoft: Color,
  val mutedDeep: Color,
  val hero: Color,
  val heroBlob: Color,
  val onHero: Color,
  val onHeroMuted: Color,
  val searchBg: Color,
  val searchText: Color,
  val searchIcon: Color,
  val heroButtonBg: Color,
  val heroButtonText: Color,
  val activeCardBg: Color,
  val activeCardText: Color,
  val activeCardMuted: Color,
  val yellow: Color,
  val yellowWash: Color,
  val onYellow: Color,
  val onYellowSoft: Color,
  val lavender: Color,
  val lavenderWash: Color,
  val onLavender: Color,
  val mint: Color,
  val mintWash: Color,
  val onMint: Color,
  val coral: Color,
  val coralWash: Color,
  val onCoral: Color,
  val navBg: Color,
  val navBorder: Color,
  val navInactive: Color,
  val navActiveCircle: Color,
  val navActiveIcon: Color,
  val navActiveLabel: Color,
  val railLine: Color,
  val railDot: Color
)

val PanelLightTheme = PanelThemePalette(
  isDark = false,
  canvas = PanelColors.Canvas,
  ink = PanelColors.Ink,
  card = PanelColors.CardWhite,
  hairline = PanelColors.Hairline,
  hairlineSoft = PanelColors.HairlineSoft,
  muted = PanelColors.Muted,
  mutedSoft = PanelColors.MutedSoft,
  mutedDeep = PanelColors.MutedDeep,
  hero = PanelColors.Lavender,
  heroBlob = PanelColors.LavenderBlob,
  onHero = PanelColors.OnLavender,
  onHeroMuted = Color(0xFF4B3D7A),
  searchBg = PanelColors.CardWhite,
  searchText = PanelColors.Muted,
  searchIcon = PanelColors.MutedDeep,
  heroButtonBg = PanelColors.Ink,
  heroButtonText = Color.White,
  activeCardBg = PanelColors.Ink,
  activeCardText = Color.White,
  activeCardMuted = Color(0xFFC4BEB5),
  yellow = PanelColors.Yellow,
  yellowWash = PanelColors.YellowWash,
  onYellow = PanelColors.OnYellow,
  onYellowSoft = PanelColors.OnYellowSoft,
  lavender = PanelColors.Lavender,
  lavenderWash = PanelColors.LavenderWash,
  onLavender = PanelColors.OnLavender,
  mint = PanelColors.Mint,
  mintWash = PanelColors.MintWash,
  onMint = PanelColors.OnMint,
  coral = PanelColors.Coral,
  coralWash = PanelColors.CoralWash,
  onCoral = PanelColors.OnCoral,
  navBg = PanelColors.Ink,
  navBorder = Color(0xFF28262E),
  navInactive = Color(0xFFA09990),
  navActiveCircle = PanelColors.Yellow,
  navActiveIcon = PanelColors.Ink,
  navActiveLabel = PanelColors.Yellow,
  railLine = Color(0xFFE3D8C8),
  railDot = Color(0xFFD5C8B5)
)

val PanelDarkTheme = PanelThemePalette(
  isDark = true,
  canvas = Color(0xFF131218),
  ink = Color(0xFFF6EFE6),
  card = Color(0xFF1C1A24),
  hairline = Color(0xFF2E2A3A),
  hairlineSoft = Color(0xFF242130),
  muted = Color(0xFFADA397),
  mutedSoft = Color(0xFF837A70),
  mutedDeep = Color(0xFFCBC1B5),
  hero = Color(0xFF2E2552),
  heroBlob = Color(0xFF3E326D),
  onHero = Color(0xFFF5F0FF),
  onHeroMuted = Color(0xFFC5B8EE),
  searchBg = Color(0xFF1E1A30),
  searchText = Color(0xFFC8BFE2),
  searchIcon = Color(0xFFD8D0F0),
  heroButtonBg = PanelColors.Yellow,
  heroButtonText = Color(0xFF1E1600),
  activeCardBg = Color(0xFF2A2638),
  activeCardText = Color(0xFFF6EFE6),
  activeCardMuted = Color(0xFFB9B0A4),
  yellow = PanelColors.Yellow,
  yellowWash = Color(0xFF362C12),
  onYellow = Color(0xFFFFE58A),
  onYellowSoft = Color(0xFFF2D269),
  lavender = PanelColors.Lavender,
  lavenderWash = Color(0xFF2B2447),
  onLavender = Color(0xFFE1D8FF),
  mint = PanelColors.Mint,
  mintWash = Color(0xFF173326),
  onMint = Color(0xFFAFEBC8),
  coral = PanelColors.Coral,
  coralWash = Color(0xFF3A211B),
  onCoral = Color(0xFFFFC8B8),
  navBg = Color(0xFF201E29),
  navBorder = Color(0xFF363147),
  navInactive = Color(0xFFA69EB5),
  navActiveCircle = PanelColors.Yellow,
  navActiveIcon = Color(0xFF17161A),
  navActiveLabel = PanelColors.Yellow,
  railLine = Color(0xFF332E42),
  railDot = Color(0xFF4A4360)
)

fun panelPalette(dark: Boolean): PanelThemePalette = if (dark) PanelDarkTheme else PanelLightTheme

/** Teacher portal palette: Deep Plum hero with warm cream ink and semantic accents. */
fun teacherPanelPalette(dark: Boolean): PanelThemePalette = panelPalette(dark).copy(
  hero = if (dark) Color(0xFF33182C) else PanelColors.Plum,
  heroBlob = if (dark) Color(0xFF47243E) else PanelColors.PlumBlob,
  onHero = PanelColors.Cream,
  onHeroMuted = if (dark) Color(0xFFD8BDD0) else Color(0xFFE5CDD9),
  searchBg = if (dark) Color(0xFF24111F) else Color(0xFF3B1B33),
  searchText = if (dark) Color(0xFFCBB1C4) else Color(0xFFE3CBD9),
  searchIcon = if (dark) Color(0xFFE8D1E0) else PanelColors.Cream,
  heroButtonBg = PanelColors.Yellow,
  heroButtonText = Color(0xFF2E1E00)
)

/** Principal portal palette: Editorial Ink hero so Yellow/Coral/Lavender/Mint signal clearly. */
fun principalPanelPalette(dark: Boolean): PanelThemePalette = panelPalette(dark).copy(
  hero = if (dark) Color(0xFF23202E) else Color(0xFF1A1820),
  heroBlob = if (dark) Color(0xFF322D42) else Color(0xFF2B2736),
  onHero = PanelColors.Cream,
  onHeroMuted = if (dark) Color(0xFFBDB6CC) else Color(0xFFB8B0A6),
  searchBg = if (dark) Color(0xFF181621) else Color(0xFF26232E),
  searchText = if (dark) Color(0xFFB4AEC2) else Color(0xFFB8B0A6),
  searchIcon = PanelColors.Cream,
  heroButtonBg = PanelColors.Yellow,
  heroButtonText = Color(0xFF2B1F00)
)

/** Parent / Guardian portal palette: Calm Mint hero celebrating family trust and clarity. */
fun parentPanelPalette(dark: Boolean): PanelThemePalette = panelPalette(dark).copy(
  hero = if (dark) Color(0xFF17382A) else PanelColors.Mint,
  heroBlob = if (dark) Color(0xFF224D3A) else PanelColors.MintBlob,
  onHero = if (dark) Color(0xFFECFAF1) else PanelColors.OnMint,
  onHeroMuted = if (dark) Color(0xFFAAD9BF) else PanelColors.OnMintSoft,
  searchBg = if (dark) Color(0xFF112A20) else PanelColors.CardWhite,
  searchText = if (dark) Color(0xFFAAD9BF) else PanelColors.Muted,
  searchIcon = if (dark) Color(0xFFD2F3DF) else PanelColors.OnMintSoft,
  heroButtonBg = if (dark) PanelColors.Yellow else PanelColors.Ink,
  heroButtonText = if (dark) Color(0xFF1E1600) else Color.White
)

fun panelSubjectTint(subject: String, dark: Boolean): SubjectTint {
  val light = PanelSubjects.of(subject)
  if (!dark) return light
  val s = subject.trim().lowercase()
  return when {
    s.contains("math") -> SubjectTint(Color(0xFF2B2447), PanelColors.Lavender)
    s.contains("chemistry") || s.contains("chem lab") || s == "chem" -> SubjectTint(Color(0xFF3E2031), Color(0xFFF2AECB))
    s.contains("biology") || s.contains("bio lab") || s.contains("botany") || s.contains("zoology") -> SubjectTint(Color(0xFF173634), Color(0xFF8CD5CF))
    s.contains("physics") || (s.contains("science") && !s.contains("social") && !s.contains("computer")) -> SubjectTint(Color(0xFF3A211B), PanelColors.Coral)
    s.contains("hindi") || s.contains("sanskrit") || s.contains("marathi") || s.contains("regional") -> SubjectTint(Color(0xFF3A2818), Color(0xFFF5BC87))
    s.contains("english") || s.contains("literature") || s.contains("language") -> SubjectTint(Color(0xFF362C12), Color(0xFFF5CF84))
    s.contains("social") || s.contains("history") || s.contains("civics") || s.contains("geography") -> SubjectTint(Color(0xFF173326), PanelColors.Mint)
    s.contains("computer") || s.contains("python") || s.contains("coding") || s.contains("it ") -> SubjectTint(Color(0xFF1B2B3D), Color(0xFF9AC2EC))
    s.contains("physical education") || s.contains("sport") || s.contains("pe ") -> SubjectTint(Color(0xFF31281E), Color(0xFFCBB294))
    else -> SubjectTint(Color(0xFF242130), Color(0xFF3E394E))
  }
}
