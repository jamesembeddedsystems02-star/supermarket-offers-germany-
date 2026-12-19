package com.jamesgarapati.supermarketoffers

import android.app.Activity
import android.app.AlertDialog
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
            val text = ShoppingListCodec.clean(input.text.toString())
            if (text != null) {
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
            confirmDelete(position)
            true
        }
    }

    private fun confirmDelete(position: Int) {
        val entry = entries.getOrNull(position) ?: return
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_item_q, entry.text))
            .setPositiveButton(R.string.delete) { _, _ ->
                if (entries.remove(entry)) {
                    save(); render()
                    Toast.makeText(this, getString(R.string.item_deleted, entry.text), Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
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
        val raw = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).getString(KEY_LIST, null)
        ShoppingListCodec.decode(raw).mapTo(entries) { Entry(it.text, it.done) }
    }

    private fun save() {
        val encoded = ShoppingListCodec.encode(entries.map { ShoppingItem(it.text, it.done) })
        getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit().putString(KEY_LIST, encoded).apply()
    }

    companion object {
        private const val KEY_LIST = "shopping_list"
    }
}
