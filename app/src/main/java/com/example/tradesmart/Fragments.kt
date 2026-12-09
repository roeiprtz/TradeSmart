package com.example.tradesmart

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tradesmart.databinding.*
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun RecyclerView.setup(adapter: RowAdapter) {
    layoutManager = LinearLayoutManager(context)
    this.adapter = adapter
}

private fun Fragment.openUrl(url: String?) {
    if (url.isNullOrBlank()) return
    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

// ============ Home: watchlist + live prices (API + MVVM + RecyclerView) ============
class HomeFragment : Fragment() {
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val vm: MarketViewModel by activityViewModels()
    private val analysisVm: AnalysisViewModel by activityViewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        // Tap a stock = AI analysis (structured JSON), long press = delete
        val adapter = RowAdapter(
            onClick = { row ->
                val stock = vm.stocks.value?.firstOrNull { it.symbol == row.title }
                if (stock != null) {
                    Toast.makeText(context, "מנתח את ${stock.symbol}...", Toast.LENGTH_SHORT).show()
                    analysisVm.analyze(stock)
                }
            },
            onLongClick = { vm.remove(it.title) }
        )
        analysisVm.analysis.observe(viewLifecycleOwner) { result ->
            if (result != null) showAnalysis(result.first, result.second)
        }
        analysisVm.errorMsg.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                analysisVm.errorMsg.value = null
            }
        }
        b.recycler.setup(adapter)
        vm.stocks.observe(viewLifecycleOwner) { list ->
            adapter.submit(list.map { Row(it.symbol, "מחיר: ${it.price}   שינוי: ${it.change}") })
        }
        vm.error.observe(viewLifecycleOwner) { it?.let { m -> Toast.makeText(context, m, Toast.LENGTH_SHORT).show() } }

        b.btnAdd.setOnClickListener {
            val sym = b.etSymbol.text.toString().trim()
            if (sym.isNotEmpty()) { vm.add(sym); b.etSymbol.text.clear() }
        }
        b.btnRefresh.setOnClickListener { vm.refreshNow() }
    }

    // Shows the parsed StockAnalysis object in a small card
    private fun showAnalysis(symbol: String, a: StockAnalysis) {
        val d = DialogAnalysisBinding.inflate(layoutInflater)
        val risk = when (a.risk_level.lowercase()) {
            "low" -> "נמוכה"
            "medium" -> "בינונית"
            "high" -> "גבוהה"
            else -> a.risk_level
        }
        d.tvRisk.text = "רמת סיכון: $risk"
        d.tvSummary.text = a.summary
        d.tvTip.text = "💡 ${a.tip}"
        AlertDialog.Builder(requireContext())
            .setTitle("ניתוח AI: $symbol")
            .setView(d.root)
            .setPositiveButton("סגור", null)
            .setOnDismissListener { analysisVm.clear() }
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ Live broadcasts (links to brokers) ============
class LiveFragment : Fragment() {
    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: ContentViewModel by activityViewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentListBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.tvHeader.text = "שידורים חיים – ניתוח שוק"
        val adapter = RowAdapter(onClick = { openUrl(it.url) })
        b.recycler.setup(adapter)
        vm.brokers.observe(viewLifecycleOwner) { list ->
            adapter.submit(list.map { Row(it.name, "לחץ לצפייה בשידור", it.url) })
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ Learning videos ============
class LearnFragment : Fragment() {
    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: ContentViewModel by activityViewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentListBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.tvHeader.text = "חומרי לימוד – מניות והשקעות"
        val adapter = RowAdapter(onClick = { openUrl(it.url) })
        b.recycler.setup(adapter)
        vm.videos.observe(viewLifecycleOwner) { list ->
            adapter.submit(list.map { Row(it.title, "לחץ לצפייה", it.url) })
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ AI chatbot (Gemini) ============
class AiChatFragment : Fragment() {
    private var _b: FragmentChatBinding? = null
    private val b get() = _b!!
    private val vm: ChatViewModel by activityViewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentChatBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.tvHeader.text = "שאל את ה-AI"
        val adapter = RowAdapter()
        b.recycler.setup(adapter)
        vm.messages.observe(viewLifecycleOwner) { list ->
            adapter.submit(list.map { Row(if (it.isUser) "אתה" else "AI", it.text) })
            b.recycler.scrollToPosition(list.size - 1)
        }
        b.btnSend.setOnClickListener {
            val q = b.etMessage.text.toString().trim()
            if (q.isNotEmpty()) { vm.send(q); b.etMessage.text.clear() }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ Comments (Firestore, real time) ============
class CommentsFragment : Fragment() {
    private var _b: FragmentChatBinding? = null
    private val b get() = _b!!
    private val vm: ContentViewModel by activityViewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentChatBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.tvHeader.text = "תגובות ופוסטים על מניות"
        val adapter = RowAdapter()
        b.recycler.setup(adapter)
        vm.comments.observe(viewLifecycleOwner) { list ->
            adapter.submit(list.map { Row(it.user, it.text) })
            if (list.isNotEmpty()) b.recycler.scrollToPosition(list.size - 1)
        }
        b.btnSend.setOnClickListener {
            val text = b.etMessage.text.toString().trim()
            val user = FirebaseAuth.getInstance().currentUser
            val name = user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email ?: "אנונימי"
            if (text.isNotEmpty()) { vm.sendComment(name, text); b.etMessage.text.clear() }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ Economic calendar with filter logic ============
class CalendarFragment : Fragment() {
    private var _b: FragmentCalendarBinding? = null
    private val b get() = _b!!
    private val vm: ContentViewModel by activityViewModels()
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private var selectedDate: String = fmt.format(Calendar.getInstance().time)
    private var importance = "All"      // All / High / Medium / Low
    private var showWeek = false        // false = selected day, true = next 7 days
    private var allEvents: List<EconEvent> = emptyList()
    private val adapter = RowAdapter()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentCalendarBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.recycler.setup(adapter)

        val options = listOf("All", "High", "Medium", "Low")
        b.spinnerImportance.adapter =
            ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, options)
        b.spinnerImportance.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                importance = options[pos]; applyFilter()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        b.calendarView.setOnDateChangeListener { _, y, m, d ->
            selectedDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
            applyFilter()
        }
        b.switchWeek.setOnCheckedChangeListener { _, checked -> showWeek = checked; applyFilter() }

        vm.events.observe(viewLifecycleOwner) { allEvents = it; applyFilter() }
    }

    private fun applyFilter() {
        val start = fmt.parse(selectedDate)!!
        val end = Calendar.getInstance().apply { time = start; add(Calendar.DAY_OF_YEAR, 7) }.time

        val filtered = allEvents
            .filter { importance == "All" || it.importance.equals(importance, true) }
            .filter { e ->
                val d = runCatching { fmt.parse(e.date) }.getOrNull() ?: return@filter false
                if (showWeek) !d.before(start) && d.before(end) else e.date == selectedDate
            }
            .sortedBy { it.date }

        adapter.submit(filtered.map { Row(it.title, "${it.date}  •  חשיבות: ${it.importance}") })
        b.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

// ============ Profile ============
class ProfileFragment : Fragment() {
    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentProfileBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        val user = FirebaseAuth.getInstance().currentUser
        b.tvName.text = user?.displayName ?: "-"
        b.tvEmail.text = user?.email ?: "-"

        // SharedPreferences: dark mode
        b.switchDark.isChecked = Prefs.darkMode(requireContext())
        b.switchDark.setOnCheckedChangeListener { _, on ->
            Prefs.setDarkMode(requireContext(), on)
            AppCompatDelegate.setDefaultNightMode(
                if (on) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }

        b.btnResetPassword.setOnClickListener {
            user?.email?.let { email ->
                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                Toast.makeText(context, "נשלח מייל לאיפוס סיסמה", Toast.LENGTH_LONG).show()
            }
        }

        b.btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            requireActivity().finishAffinity()
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
