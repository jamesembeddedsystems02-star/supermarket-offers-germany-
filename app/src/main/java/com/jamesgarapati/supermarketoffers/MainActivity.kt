package com.jamesgarapati.supermarketoffers

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import java.io.IOException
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
    private val mainHandler = Handler(Looper.getMainLooper())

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
        plzInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                savePlz(plzInput.text.toString().trim())
                hideKeyboard()
                true
            } else false
        }
        findViewById<Button>(R.id.use_location).setOnClickListener { useLocation() }
        findViewById<Button>(R.id.nearby_map).setOnClickListener { openNearbyMap() }

        adapter = SourceAdapter()
        val list = findViewById<ListView>(R.id.source_list)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            (adapter.getItem(position) as? SourceRow.Item)?.let { openSource(it.source) }
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            (adapter.getItem(position) as? SourceRow.Item)?.let { toggleFavorite(it.source) }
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
            setReminder(!item.isChecked)
            true
        }
        R.id.action_shopping_list -> {
            startActivity(Intent(this, ShoppingListActivity::class.java))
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
            // Turn on only once the user allows notifications (see onRequestPermissionsResult).
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFICATIONS)
            return
        }
        Reminder.setEnabled(this, enable)
        invalidateOptionsMenu()
        toast(
            getString(
                when {
                    !enable -> R.string.reminder_off
                    Reminder.canNotify(this) -> R.string.reminder_on
                    else -> R.string.notifications_blocked
                }
            )
        )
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

    private fun savePlz(plz: String, quiet: Boolean = false) {
        if (!Plz.isValid(plz)) {
            toast(getString(R.string.invalid_plz))
            return
        }
        prefs.edit().putString(KEY_PLZ, plz).apply()
        if (plzInput.text.toString() != plz) plzInput.setText(plz)
        updateStatus()
        if (!quiet) toast(getString(R.string.plz_saved, plz))
    }

    private fun currentPlz(): String? = prefs.getString(KEY_PLZ, null)?.takeIf { it.isNotBlank() }

    private fun updateStatus() {
        val plz = currentPlz()
        statusText.text = if (plz == null) getString(R.string.status_no_plz)
        else getString(R.string.status_plz, plz)
    }

    // ---- Sources ------------------------------------------------------------------

    private fun openSource(source: Source) {
        // A valid code typed but not yet saved is what the user means: save it.
        val typed = plzInput.text.toString().trim()
        if (typed != currentPlz() && Plz.isValid(typed)) savePlz(typed, quiet = true)

        val plz = currentPlz()
        if (plz == null) {
            toast(getString(R.string.status_no_plz))
        } else {
            // Most sites ask for a postal code; put it on the clipboard so it can be pasted.
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("PLZ", plz))
            // Android 13+ shows its own "copied" confirmation.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(getString(R.string.plz_copied, plz))
        }
        Browser.open(this, source.url)
    }

    private fun hideKeyboard() {
        getSystemService(InputMethodManager::class.java)
            .hideSoftInputFromWindow(plzInput.windowToken, 0)
    }

    private fun favorites(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    private fun toggleFavorite(source: Source) {
        val favs = favorites().toMutableSet()
        val added = favs.add(source.id)
        if (!added) favs.remove(source.id)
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
        val lm = getSystemService(LocationManager::class.java)
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            toast(getString(R.string.location_off))
            return
        }
        val recent = providers
            .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.takeIf { System.currentTimeMillis() - it.time < 30 * 60 * 1000 }
        if (recent != null) {
            resolvePlz(recent)
            return
        }
        statusText.text = getString(R.string.locating)
        requestFreshLocation(lm, providers.first())
    }

    /** One fresh location fix, giving up after [LOCATION_TIMEOUT_MS]. */
    private fun requestFreshLocation(lm: LocationManager, provider: String) {
        val signal = CancellationSignal()
        var delivered = false
        val onResult: (Location?) -> Unit = { location ->
            if (!delivered && !isDestroyed) {
                delivered = true
                mainHandler.removeCallbacksAndMessages(LOCATION_TIMEOUT_TOKEN)
                if (location != null) resolvePlz(location) else locationFailed()
            }
        }
        mainHandler.postAtTime(
            { signal.cancel(); onResult(null) },
            LOCATION_TIMEOUT_TOKEN,
            SystemClock.uptimeMillis() + LOCATION_TIMEOUT_MS
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lm.getCurrentLocation(provider, signal, mainExecutor) { onResult(it) }
            } else {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, object : LocationListener {
                    override fun onLocationChanged(location: Location) = onResult(location)
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) = onResult(null)
                }, Looper.getMainLooper())
            }
        } catch (e: SecurityException) {
            onResult(null)
        } catch (e: IllegalArgumentException) {
            onResult(null) // provider vanished between check and request
        }
    }

    private fun locationFailed() {
        toast(getString(R.string.location_failed))
        updateStatus()
    }

    private fun resolvePlz(location: Location) {
        if (!Geocoder.isPresent()) {
            locationFailed()
            return
        }
        val geocoder = Geocoder(this, Locale.GERMANY)
        val onAddress: (Address?) -> Unit = { address ->
            runOnUiThread { if (!isDestroyed) applyAddress(address) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(location.latitude, location.longitude, 1, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) = onAddress(addresses.firstOrNull())
                override fun onError(errorMessage: String?) = onAddress(null)
            })
        } else {
            Thread {
                val address = try {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                } catch (e: IOException) {
                    null
                } catch (e: IllegalArgumentException) {
                    null
                }
                onAddress(address)
            }.start()
        }
    }

    private fun applyAddress(address: Address?) {
        val plz = address?.postalCode
        when {
            address == null -> locationFailed()
            address.countryCode != "DE" -> {
                toast(getString(R.string.outside_germany, address.countryName ?: address.countryCode ?: "?"))
                updateStatus()
            }
            plz.isNullOrBlank() || !Plz.isValid(plz) -> locationFailed()
            else -> savePlz(plz.orEmpty())
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(LOCATION_TIMEOUT_TOKEN)
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val granted = grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        when (requestCode) {
            REQ_LOCATION -> if (granted) useLocation() else toast(getString(R.string.location_denied))
            REQ_NOTIFICATIONS -> if (granted) setReminder(true) else toast(getString(R.string.notifications_denied))
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    // ---- List adapter: favourites + category headers + sources, with search -------

    private inner class SourceAdapter : BaseAdapter() {
        private var rows: List<SourceRow> = build()

        fun refresh() {
            rows = build()
            notifyDataSetChanged()
        }

        private fun build() = SourceFilter.rows(Sources.ALL, query, favorites(), R.string.cat_favorites)

        override fun getCount() = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (rows[position] is SourceRow.Header) 0 else 1
        override fun isEnabled(position: Int) = rows[position] is SourceRow.Item
        override fun areAllItemsEnabled() = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(this@MainActivity)
            return when (val row = rows[position]) {
                is SourceRow.Header -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_header, parent, false)
                    (v as TextView).setText(row.titleRes)
                    v
                }
                is SourceRow.Item -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_source, parent, false)
                    v.findViewById<TextView>(R.id.source_name).text = row.source.name
                    v.findViewById<TextView>(R.id.source_desc).text = row.source.region
                        ?.let { getString(R.string.desc_region, it) }
                        ?: getString(R.string.desc_nationwide)
                    val star = v.findViewById<TextView>(R.id.source_star)
                    star.text = getString(if (row.favorite) R.string.star_on else R.string.star_off)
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
        private const val LOCATION_TIMEOUT_MS = 20_000L
        private val LOCATION_TIMEOUT_TOKEN = Any()
        private const val PRIVACY_URL =
            "https://github.com/jamesembeddedsystems02-star/supermarket-offers-germany-/blob/main/docs/privacy-policy.md"
    }
}
