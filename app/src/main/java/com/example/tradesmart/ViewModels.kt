package com.example.tradesmart

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/** Watchlist + live quotes from the API */
class MarketViewModel : ViewModel() {
    private val _stocks = MutableLiveData<List<Stock>>(emptyList())
    val stocks: LiveData<List<Stock>> = _stocks
    val error = MutableLiveData<String?>()

    private val symbolsLive = Repository.watchlistSymbols()

    private val symbolsObserver = androidx.lifecycle.Observer<List<String>> { refresh(it) }

    init {
        // When the Firestore watchlist changes -> refresh prices
        symbolsLive.observeForever(symbolsObserver)
    }

    private fun refresh(symbols: List<String>) {
        viewModelScope.launch {
            val old = _stocks.value ?: emptyList()
            val result = mutableListOf<Stock>()
            for (s in symbols) {
                val previous = old.firstOrNull { it.symbol == s }
                try {
                    val q = Network.alpha.quote(s, Config.ALPHA_KEY).quote
                    val price = q?.get("05. price")
                    if (price != null) {
                        result.add(Stock(s, price, q["10. change percent"] ?: "-"))
                    } else {
                        error.value = "Alpha Vantage: limit reached, try again later"
                        result.add(previous ?: Stock(s))
                    }
                } catch (e: Exception) {
                    error.value = "API error: ${e.message}"
                    result.add(previous ?: Stock(s))
                }
                delay(1500)
            }
            _stocks.value = result
        }
    }

    fun refreshNow() = refresh(symbolsLive.value ?: emptyList())
    fun add(symbol: String) = Repository.addSymbol(symbol.trim())
    fun remove(symbol: String) = Repository.removeSymbol(symbol)

    override fun onCleared() {
        symbolsLive.removeObserver(symbolsObserver)
    }
}

/** Videos, brokers, comments, calendar events (all from Firebase) */
class ContentViewModel : ViewModel() {
    val videos = Repository.videos()
    val brokers = Repository.brokers()
    val comments = Repository.comments()
    val events = Repository.events()

    fun sendComment(user: String, text: String) = Repository.addComment(user, text)
}

/** AI chatbot (Gemini) */
class ChatViewModel : ViewModel() {
    private val list = mutableListOf(ChatMessage("שלום! שאל אותי כל שאלה על שוק ההון 📈", false))
    private val _messages = MutableLiveData<List<ChatMessage>>(list.toList())
    val messages: LiveData<List<ChatMessage>> = _messages

    fun send(question: String) {
        list.add(ChatMessage(question, true))
        _messages.value = list.toList()
        viewModelScope.launch {
            val answer = try {
                val prompt = "You are a friendly finance tutor for beginners. Answer briefly, in Hebrew. Question: $question"
                val res = Network.gemini.ask(
                    Config.GEMINI_MODEL, Config.GEMINI_KEY,
                    GeminiRequest(listOf(GContent(listOf(GPart(prompt)))))
                )
                res.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "אין תשובה"
            } catch (e: Exception) {
                "שגיאה: ${e.message}"
            }
            list.add(ChatMessage(answer, false))
            _messages.value = list.toList()
        }
    }
}

/**
 * AI stock analysis with STRUCTURED output:
 * we ask Gemini for JSON in a fixed schema, parse it into a StockAnalysis object,
 * show it to the user and save it to Firestore.
 */
class AnalysisViewModel : ViewModel() {
    // Pair(symbol, parsed analysis); null = nothing to show
    private val _analysis = MutableLiveData<Pair<String, StockAnalysis>?>()
    val analysis: LiveData<Pair<String, StockAnalysis>?> = _analysis
    val errorMsg = MutableLiveData<String?>()

    fun analyze(stock: Stock) {
        viewModelScope.launch {
            try {
                val prompt = "You are a finance tutor for beginners. Give a short educational overview " +
                    "(not investment advice) of the stock with ticker ${stock.symbol}. " +
                    "Current price: ${stock.price}, daily change: ${stock.change}. " +
                    "Answer ONLY as JSON with these fields: " +
                    "risk_level (Low, Medium or High: the general volatility/risk of this kind of stock), " +
                    "summary (two short sentences in Hebrew about the company and what the numbers mean), " +
                    "tip (one short educational tip in Hebrew)."

                // The schema tells Gemini exactly which JSON fields to return
                val schema = mapOf(
                    "type" to "OBJECT",
                    "properties" to mapOf(
                        "risk_level" to mapOf("type" to "STRING", "enum" to listOf("Low", "Medium", "High")),
                        "summary" to mapOf("type" to "STRING"),
                        "tip" to mapOf("type" to "STRING")
                    ),
                    "required" to listOf("risk_level", "summary", "tip")
                )

                val res = Network.gemini.ask(
                    Config.GEMINI_MODEL, Config.GEMINI_KEY,
                    GeminiRequest(
                        listOf(GContent(listOf(GPart(prompt)))),
                        GenerationConfig("application/json", schema)
                    )
                )
                val raw = res.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: throw IllegalStateException("אין תשובה מה-AI")

                // Parsing: JSON text -> StockAnalysis object
                val json = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                val parsed = Gson().fromJson(json, StockAnalysis::class.java)
                if (parsed == null || parsed.summary.isBlank()) {
                    throw IllegalStateException("התשובה לא בפורמט הצפוי")
                }

                _analysis.value = Pair(stock.symbol, parsed)
                Repository.saveAnalysis(stock, parsed)   // write to Firestore
            } catch (e: Exception) {
                errorMsg.value = "שגיאה בניתוח: ${e.message}"
            }
        }
    }

    fun clear() { _analysis.value = null }
}
