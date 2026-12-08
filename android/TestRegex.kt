fun main() {
    val amountRegex = Regex(""(?:rs\.?|inr|?)\s*([\d,]+(?:\.\d{1,2})?)"", RegexOption.IGNORE_CASE)
    val match = amountRegex.find("Rs. 50 sent to John")
    println(match?.groupValues)
    val match2 = amountRegex.find("₹50 spent at Grocery")
    println(match2?.groupValues)
}
