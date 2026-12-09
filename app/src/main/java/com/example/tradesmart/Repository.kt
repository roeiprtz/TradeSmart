package com.example.tradesmart

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

/**
 * Firestore structure:
 *  users/{uid}/watchlist/{SYMBOL}      -> { symbol }
 *  users/{uid}/analyses/{SYMBOL}       -> { symbol, price, change, risk_level, summary, tip, time }
 *  videos/{id}                         -> { title, url }
 *  brokers/{id}                        -> { name, url }
 *  comments/{id}                       -> { user, text, time }
 *  events/{id}                         -> { title, date (yyyy-MM-dd), importance (High/Medium/Low) }
 */
object Repository {
    private val db get() = FirebaseFirestore.getInstance()
    val uid: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    fun watchlistSymbols(): LiveData<List<String>> {
        val live = MutableLiveData<List<String>>()
        val id = uid ?: return live
        db.collection("users").document(id).collection("watchlist")
            .addSnapshotListener { snap, _ ->
                live.value = snap?.documents?.map { it.id } ?: emptyList()
            }
        return live
    }

    fun addSymbol(symbol: String) {
        val id = uid ?: return
        db.collection("users").document(id).collection("watchlist")
            .document(symbol.uppercase()).set(mapOf("symbol" to symbol.uppercase()))
    }

    fun removeSymbol(symbol: String) {
        val id = uid ?: return
        db.collection("users").document(id).collection("watchlist").document(symbol).delete()
    }

    /** Saves the parsed AI analysis of a stock under the current user (one document per symbol). */
    fun saveAnalysis(stock: Stock, a: StockAnalysis) {
        val id = uid ?: return
        db.collection("users").document(id).collection("analyses")
            .document(stock.symbol.uppercase())
            .set(
                mapOf(
                    "symbol" to stock.symbol.uppercase(),
                    "price" to stock.price,
                    "change" to stock.change,
                    "risk_level" to a.risk_level,
                    "summary" to a.summary,
                    "tip" to a.tip,
                    "time" to System.currentTimeMillis()
                )
            )
    }

    fun videos(): LiveData<List<VideoItem>> = listen("videos", VideoItem::class.java)
    fun brokers(): LiveData<List<BrokerLive>> = listen("brokers", BrokerLive::class.java)
    fun events(): LiveData<List<EconEvent>> = listen("events", EconEvent::class.java)

    fun comments(): LiveData<List<CommentItem>> {
        val live = MutableLiveData<List<CommentItem>>()
        db.collection("comments").orderBy("time", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                live.value = snap?.toObjects(CommentItem::class.java) ?: emptyList()
            }
        return live
    }

    fun addComment(user: String, text: String) {
        db.collection("comments").add(CommentItem(user, text, System.currentTimeMillis()))
    }

    private fun <T : Any> listen(collection: String, cls: Class<T>): LiveData<List<T>> {
        val live = MutableLiveData<List<T>>()
        db.collection(collection).addSnapshotListener { snap, _ ->
            live.value = snap?.toObjects(cls) ?: emptyList()
        }
        return live
    }
}
