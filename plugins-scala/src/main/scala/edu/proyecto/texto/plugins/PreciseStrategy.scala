package edu.proyecto.texto.plugins

import edu.proyecto.texto.api.{AbstractTextStrategy, Context, PluginInfo, TextAnalysis, WordCount}

import java.util.Locale
import java.util.OptionalDouble
import java.util.regex.Pattern
import scala.jdk.CollectionConverters.*

/** Nivel de lectura según la escala Fernández-Huerta (enum de Scala 3). */
enum ReadingLevel(val label: String):
  case VeryEasy extends ReadingLevel("muy fácil")
  case Easy extends ReadingLevel("fácil")
  case SlightlyEasy extends ReadingLevel("algo fácil")
  case Normal extends ReadingLevel("normal")
  case SlightlyHard extends ReadingLevel("algo difícil")
  case Hard extends ReadingLevel("difícil")
  case VeryHard extends ReadingLevel("muy difícil")

object ReadingLevel:
  /** Traduce el puntaje Fernández-Huerta a su nivel (pattern matching con guardas). */
  def fromScore(score: Double): ReadingLevel = score match
    case s if s >= 90 => VeryEasy
    case s if s >= 80 => Easy
    case s if s >= 70 => SlightlyEasy
    case s if s >= 60 => Normal
    case s if s >= 50 => SlightlyHard
    case s if s >= 30 => Hard
    case _            => VeryHard

/**
 * Componente preciso, escrito en Scala 3: contadores, top de palabras sin "stopwords",
 * legibilidad Fernández-Huerta y riqueza léxica.
 *
 * Extiende la clase abstracta Java [[AbstractTextStrategy]]: el núcleo lo trata igual que a un plugin Java.
 */
@PluginInfo(id = "precise", description = "Análisis completo: top palabras, legibilidad y riqueza léxica",
  version = "1.0.0", language = "Scala")
class PreciseStrategy extends AbstractTextStrategy("precise"):
  import PreciseStrategy.*

  /** Solo atiende textos que caben en memoria con comodidad. */
  override def supports(context: Context): Boolean = context.textLength() <= MaxChars

  override protected def analyze(input: String): TextAnalysis =
    val text = AbstractTextStrategy.requireText(input)

    val words = if text.isBlank then 0 else Whitespace.split(text.strip()).length
    val lines = if text.isEmpty then 0 else LineBreak.split(text, -1).length
    val sentences = math.max(SentenceEnd.findAllIn(text).size, if words > 0 then 1 else 0)

    val tokens = WordToken.findAllIn(text.toLowerCase(Locale.ROOT)).toList
    val top = topWords(tokens)
    val score = fernandezHuerta(tokens, sentences)
    val notes = buildNotes(tokens, score)

    TextAnalysis(text.length, words, lines, sentences, top.asJava,
      score.fold(OptionalDouble.empty())(OptionalDouble.of), notes.asJava)

object PreciseStrategy:
  val MaxChars = 1_000_000
  val TopN = 5

  private val Whitespace = Pattern.compile("\\p{javaWhitespace}+")
  private val LineBreak = Pattern.compile("\r\n|\r|\n")
  private val SentenceEnd = "[.!?…]+(?=\\p{javaWhitespace}|\\z)".r
  private val WordToken = "\\p{L}+".r
  private val StopWords = Set("que", "los", "las", "del", "una", "por", "con", "para", "como", "pero",
    "sus", "les", "más", "este", "esta", "ese", "esa", "son", "fue", "han", "hay", "muy", "ser", "sin",
    "sobre", "entre", "the", "and", "for", "are", "was", "with")

  private val Strong = "aeoáéóíúAEOÁÉÓÍÚ".toSet
  private val Weak = "iuüIUÜ".toSet
  private val Accented = "íúÍÚ".toSet

  /** Palabras más frecuentes (sin stopwords y de más de 2 letras), desempate alfabético. */
  def topWords(tokens: List[String]): List[WordCount] =
    tokens
      .filter(w => w.length > 2 && !StopWords.contains(w))
      .groupMapReduce(identity)(_ => 1)(_ + _)
      .toList
      .sortBy((w, n) => (-n, w))
      .take(TopN)
      .map((w, n) => WordCount(w, n))

  /** Sílabas de una palabra en español (heurística: núcleos vocálicos, diptongos e hiatos). */
  def syllables(word: String): Int =
    var count = 0
    var prev = ' '
    for c <- word do
      val vowel = Strong.contains(c) || Weak.contains(c)
      if vowel then
        val prevVowel = Strong.contains(prev) || Weak.contains(prev)
        val hiatus = (Strong.contains(prev) && Strong.contains(c)) || Accented.contains(c) || Accented.contains(prev)
        if !prevVowel || hiatus then count += 1
      prev = c
    math.max(count, 1)

  /** Índice Fernández-Huerta: 206.84 − 0.60·P − 1.02·F (P = sílabas/100 palabras, F = oraciones/100 palabras). */
  def fernandezHuerta(tokens: List[String], sentences: Int): Option[Double] =
    Option.when(tokens.nonEmpty) {
      val w = tokens.size.toDouble
      val p = tokens.map(syllables).sum / w * 100
      val f = sentences / w * 100
      206.84 - 0.60 * p - 1.02 * f
    }

  private def buildNotes(tokens: List[String], score: Option[Double]): List[String] =
    val readability = score.map { s =>
      val level = ReadingLevel.fromScore(s)
      String.format(Locale.ROOT, "legibilidad Fernández-Huerta %.1f (%s)", s, level.label)
    }
    val richness = Option.when(tokens.nonEmpty)(
      String.format(Locale.ROOT, "riqueza léxica %.2f (palabras distintas / total)", tokens.distinct.size.toDouble / tokens.size))
    List("análisis completo en Scala 3") ++ readability ++ richness
