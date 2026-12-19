package com.jamesgarapati.supermarketoffers

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject

/** Simple shopping list, saved on the device. Tap to tick off, long-press to delete. */
class ShoppingListActivity : Activity() {

    private data class Entry(val text: String, var done: Boolean)

    private val entries = mutableListOf<Entry>()
    private lateinit var list: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var emptyText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shopping_list)
        actionBar?.setDisplayHomeAsUpEnabled(true)

        list = findViewById(R.id.items)
        emptyText = findViewById(R.id.empty_text)
        list.emptyView = emptyText
        list.choiceMode = ListView.CHOICE_MODE_MULTIPLE
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, mutableListOf())
        list.adapter = adapter

        load()
        render()

        val input = findViewById<EditText>(R.id.item_input)
        val add = {
            val text = input.text.toString().trim()
            if (text.isNotEmpty()) {
                entries.add(Entry(text, false))
                input.setText("")
                save(); render()
                list.setSelection(entries.size - 1)
            }
        }
        findViewById<Button>(R.id.add_item).setOnClickListener { add() }
        input.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            ) { add(); true } else false
        }

        list.setOnItemClickListener { _, _, position, _ ->
            entries[position].done = list.isItemChecked(position)
            save()
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val removed = entries.removeAt(position)
            save(); render()
            Toast.makeText(this, getString(R.string.item_deleted, removed.text), Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun render() {
        adapter.clear()
        adapter.addAll(entries.map { it.text })
        adapter.notifyDataSetChanged()
        entries.forEachIndexed { i, e -> list.setItemChecked(i, e.done) }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.shopping_list, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> { finish(); true }
        R.id.action_clear_done -> {
            entries.removeAll { it.done }
            save(); render(); true
        }
        R.id.action_share -> {
            val text = entries.filter { !it.done }.joinToString("\n") { "• ${it.text}" }
            if (text.isEmpty()) {
                Toast.makeText(this, R.string.list_empty, Toast.LENGTH_SHORT).show()
            } else {
                startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text),
                        getString(R.string.share_list)
                    )
                )
            }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun load() {
        val raw = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getString(KEY_LIST, null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entries.add(Entry(o.getString("t"), o.optBoolean("d")))
            }
        }
    }

    private fun save() {
        val arr = JSONArray()
        entries.forEach { arr.put(JSONObject().put("t", it.text).put("d", it.done)) }
        getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit().putString(KEY_LIST, arr.toString()).apply()
    }

    companion object {
        private const val KEY_LIST = "shopping_list"
    }
}
