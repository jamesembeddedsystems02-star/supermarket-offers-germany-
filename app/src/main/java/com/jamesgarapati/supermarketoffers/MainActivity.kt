package com.jamesgarapati.supermarketoffers

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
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

        val adapter = SourceAdapter(this)
        val list = findViewById<ListView>(R.id.source_list)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            (adapter.getItem(position) as? Row.Item)?.let { openSource(it.source) }
        }
        findViewById<EditText>(R.id.search_input).addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = adapter.filter(s?.toString().orEmpty())
        })

        updateStatus()
    }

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

    private fun openSource(source: Source) {
        val plz = currentPlz()
        if (plz == null) toast(getString(R.string.status_no_plz))
        startActivity(
            Intent(this, WebActivity::class.java)
                .putExtra(WebActivity.EXTRA_URL, source.url)
                .putExtra(WebActivity.EXTRA_TITLE, source.name)
                .putExtra(WebActivity.EXTRA_PLZ, plz)
        )
    }

    private fun openNearbyMap() {
        val query = listOfNotNull("Supermarkt", currentPlz(), "Deutschland").joinToString(" ")
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query)))
        try {
            startActivity(geo)
        } catch (e: ActivityNotFoundException) {
            val web = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query))
            startActivity(Intent(Intent.ACTION_VIEW, web))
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
        if (requestCode == REQ_LOCATION) {
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) useLocation()
            else toast(getString(R.string.location_denied))
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    // ---- List adapter: category headers + sources, with search ------------------

    private sealed class Row {
        data class Header(val category: Category) : Row()
        data class Item(val source: Source) : Row()
    }

    private class SourceAdapter(private val context: Context) : BaseAdapter() {
        private var rows: List<Row> = build("")

        fun filter(query: String) {
            rows = build(query.trim())
            notifyDataSetChanged()
        }

        private fun build(query: String): List<Row> {
            val q = query.lowercase(Locale.getDefault())
            val matches = Sources.ALL.filter {
                q.isEmpty() || it.name.lowercase(Locale.getDefault()).contains(q) ||
                    (it.region?.lowercase(Locale.getDefault())?.contains(q) ?: false)
            }
            return Category.values().flatMap { cat ->
                val inCat = matches.filter { it.category == cat }
                if (inCat.isEmpty()) emptyList()
                else listOf(Row.Header(cat)) + inCat.map { Row.Item(it) }
            }
        }

        override fun getCount() = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getViewTypeCount() = 2
        override fun getItemViewType(position: Int) = if (rows[position] is Row.Header) 0 else 1
        override fun isEnabled(position: Int) = rows[position] is Row.Item
        override fun areAllItemsEnabled() = false

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = android.view.LayoutInflater.from(context)
            return when (val row = rows[position]) {
                is Row.Header -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_header, parent, false)
                    (v as TextView).setText(row.category.titleRes)
                    v
                }
                is Row.Item -> {
                    val v = convertView ?: inflater.inflate(R.layout.item_source, parent, false)
                    v.findViewById<TextView>(R.id.source_name).text = row.source.name
                    v.findViewById<TextView>(R.id.source_desc).text = row.source.region
                        ?.let { context.getString(R.string.desc_region, it) }
                        ?: context.getString(R.string.desc_nationwide)
                    v
                }
            }
        }
    }

    companion object {
        private const val PREFS = "settings"
        private const val KEY_PLZ = "plz"
        private const val REQ_LOCATION = 1
        private val PLZ_REGEX = Regex("^\\d{5}$")
    }
}
