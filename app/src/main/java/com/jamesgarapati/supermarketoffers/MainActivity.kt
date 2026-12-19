package com.jamesgarapati.supermarketoffers

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var plzInput: EditText
    private lateinit var statusText: TextView
    private lateinit var adapter: SourceAdapter
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        plzInput = findViewById(R.id.plz_input)
        statusText = findViewById(R.id.status_text)

        plzInput.setText(prefs.getString(KEY_PLZ, ""))
        findViewById<TextView>(R.id.today_text).text = todayText()

        findViewById<Button>(R.id.save_plz).setOnClickListener {
            savePlz(plzInput.text.toString().trim())
        }
        findViewById<Button>(R.id.use_location).setOnClickListener { useLocation() }
        findViewById<Button>(R.id.nearby_map).setOnClickListener { openNearbyMap() }
        findViewById<Button>(R.id.shopping_list).setOnClickListener {
            startActivity(Intent(this, ShoppingListActivity::class.java))
        }

        adapter = SourceAdapter()
        val list = findViewById<ListView>(R.id.source_list)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            (adapter.getItem(position) as? Row.Item)?.let { openSource(it.source) }
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            (adapter.getItem(position) as? Row.Item)?.let { toggleFavorite(it.source) }
            true
        }
        findViewById<EditText>(R.id.search_input).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString()?.trim().orEmpty()
                adapter.refresh()
            }
        })

        updateStatus()
        Reminder.ensureScheduled(this)
    }

    // ---- Menu: reminder toggle --------------------------------------------------

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        menu.findItem(R.id.action_reminder).isChecked = Reminder.isEnabled(this)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_reminder -> {
            val enable = !item.isChecked
            item.isChecked = enable
            setReminder(enable)
            true
        }
        R.id.action_privacy -> {
            Browser.open(this, PRIVACY_URL)
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun setReminder(enable: Boolean) {
        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS)
        }
        Reminder.setEnabled(this, enable)
        toast(getString(if (enable) R.string.reminder_on else R.string.reminder_off))
    }

    // ---- Header -------------------------------------------------------------------

    private fun todayText(): String {
        val today = LocalDate.now()
        val fmt = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
        val hint = when (today.dayOfWeek) {
            DayOfWeek.MONDAY -> getString(R.string.hint_monday)
            DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> getString(R.string.hint_weekend)
            else -> getString(R.string.hint_weekday)
        }
        return getString(R.string.today_format, today.format(fmt), hint)
    }

    private fun savePlz(plz: String) {
        if (!PLZ_REGEX.matches(plz)) {
            toast(getString(R.string.invalid_plz))
            return
        }
        prefs.edit().putString(KEY_PLZ, plz).apply()
        plzInput.setText(plz)
        updateStatus()
        toast(getString(R.string.plz_saved, plz))
    }

    private fun currentPlz(): String? = prefs.getString(KEY_PLZ, null)?.takeIf { it.isNotBlank() }

    private fun updateStatus() {
        val plz = currentPlz()
        statusText.text = if (plz == null) getString(R.string.status_no_plz)
        else getString(R.string.status_plz, plz)
    }

    // ---- Sources ------------------------------------------------------------------

    private fun openSource(source: Source) {
        val plz = currentPlz()
        if (plz == null) {
            toast(getString(R.string.status_no_plz))
        } else {
            // Most sites ask for a postal code; put it on the clipboard so it can be pasted.
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("PLZ", plz))
            toast(getString(R.string.plz_copied, plz))
        }
        Browser.open(this, source.url)
    }

    private fun favorites(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    private fun toggleFavorite(source: Source) {
        val favs = favorites().toMutableSet()
        val added = favs.add(source.name)
        if (!added) favs.remove(source.name)
        prefs.edit().putStringSet(KEY_FAVORITES, favs).apply()
        adapter.refresh()
        toast(getString(if (added) R.string.fav_added else R.string.fav_removed, source.name))
    }

    private fun openNearbyMap() {
        val q = listOfNotNull("Supermarkt", currentPlz(), "Deutschland").joinToString(" ")
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(q)))
        try {
            startActivity(geo)
        } catch (e: ActivityNotFoundException) {
            Browser.open(this, "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(q))
        }
    }

    // ---- Location -> postal code -------------------------------------------------

    private fun useLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
            return
        }
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            toast(getString(R.string.location_off))
            return
        }
        val last = providers
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 30 * 60 * 1000) {
            resolvePlz(last)
            return
        }
        statusText.text = getString(R.string.locating)
        try {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(providers.first(), object : LocationListener {
                override fun onLocationChanged(location: Location) = resolvePlz(location)
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }, Looper.getMainLooper())
        } catch (e: SecurityException) {
            toast(getString(R.string.location_failed))
            updateStatus()
        }
    }

    private fun resolvePlz(location: Location) {
        if (!Geocoder.isPresent()) {
            toast(getString(R.string.location_failed))
            updateStatus()
            return
        }
        Thread {
            val address = runCatching {
                @Suppress("DEPRECATION")
                Geocoder(this, Locale.GERMANY).getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()
            }.getOrNull()
            runOnUiThread {
                when {
                    address == null -> {
                        toast(getString(R.string.location_failed)); updateStatus()
                    }
                    address.countryCode != "DE" -> {
                        toast(getString(R.string.outside_germany, address.countryName ?: address.countryCode ?: "?"))
                        updateStatus()
                    }
                    address.postalCode.isNullOrBlank() -> {
                        toast(getString(R.string.location_failed)); updateStatus()
                    }
                    else -> savePlz(address.postalCode)
                }
            }
        }.start()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            REQ_LOCATION -> if (granted) useLocation() else toast(getString(R.string.location_denied))
            REQ_NOTIFICATIONS -> if (!granted) toast(getString(R.string.notifications_denied))
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    // ---- List adapter: favourites + category headers + sources, with search -------

    private sealed class Row {
        data class Header(val titleRes: Int) : Row()
        data class Item(val source: Source, val favorite: Boolean) : Row()
    }

    private inner class SourceAdapter : BaseAdapter() {
        private var rows: List<Row> = build()

        fun refresh() {
            rows = build()
            notifyDataSetChanged()
        }

        private fun build(): List<Row> {
            val q = query.lowercase(Locale.getDefault())
            val favs = favorites()
            val matches = Sources.ALL.filter {
                q.isEmpty() || it.name.lowercase(Locale.getDefault()).contains(q) ||
                    (it.region?.lowercase(Locale.getDefault())?.contains(q) ?: false)
            }
            val result = mutableListOf<Row>()
            val favMatches = matches.filter { it.name in favs }
            if (favMatches.isNotEmpty()) {
                result += Row.Header(R.string.cat_favorites)
                result += favMatches.map { Row.Item(it, true) }
            }
            for (cat in Category.entries) {
                val inCat = matches.filter { it.category == cat && it.name !in favs }
                if (inCat.isNotEmpty()) {
                    result += Row.Header(cat.titleRes)
                    result += inCat.map { Row.Item(it, false) }
                }
            }
            return result
        }

        override fun getCount() = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (rows[position] is Row.Header) 0 else 1
        override fun isEnabled(position: Int) = rows[position] is Row.Item
        override fun areAllItemsEnabled() = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(this@MainActivity)
            return when (val row = rows[position]) {
                is Row.Header -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_header, parent, false)
                    (v as TextView).setText(row.titleRes)
                    v
                }
                is Row.Item -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_source, parent, false)
                    v.findViewById<TextView>(R.id.source_name).text = row.source.name
                    v.findViewById<TextView>(R.id.source_desc).text = row.source.region
                        ?.let { getString(R.string.desc_region, it) }
                        ?: getString(R.string.desc_nationwide)
                    val star = v.findViewById<TextView>(R.id.source_star)
                    star.text = if (row.favorite) "★" else "☆"
                    star.contentDescription = getString(
                        if (row.favorite) R.string.fav_remove_cd else R.string.fav_add_cd, row.source.name
                    )
                    star.setOnClickListener { toggleFavorite(row.source) }
                    v
                }
            }
        }
    }

    companion object {
        const val PREFS = "settings"
        private const val KEY_PLZ = "plz"
        private const val KEY_FAVORITES = "favorites"
        private const val REQ_LOCATION = 1
        private const val REQ_NOTIFICATIONS = 2
        private val PLZ_REGEX = Regex("^\\d{5}$")
        private const val PRIVACY_URL =
            "https://github.com/jamesembeddedsystems02-star/supermarket-offers-germany-/blob/main/docs/privacy-policy.md"
    }
}
