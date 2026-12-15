package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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
  private val Physics = SubjectTint(Color(0xFFFFDFD3), Color(0xFFFFC0AE))
  private val EnglishLiterature = SubjectTint(Color(0xFFFBE6B8), Color(0xFFF9DBA6))
  private val SocialStudies = SubjectTint(Color(0xFFD5F1E1), Color(0xFFA8E6C1))
  private val ComputerScience = SubjectTint(Color(0xFFD9E2EC), Color(0xFFB7C6D8))
  private val PhysicalEducation = SubjectTint(Color(0xFFF1E2CB), Color(0xFFE0CDB4))
  private val Neutral = SubjectTint(Color(0xFFF1EADF), Color(0xFFEFE5D6))

  fun of(subject: String): SubjectTint = when (subject.trim().lowercase()) {
    "mathematics", "maths", "math" -> Mathematics
    "physics", "physics lab" -> Physics
    "english literature", "english language", "english" -> EnglishLiterature
    "social studies", "history & civics" -> SocialStudies
    "computer science" -> ComputerScience
    "physical education" -> PhysicalEducation
    else -> Neutral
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
