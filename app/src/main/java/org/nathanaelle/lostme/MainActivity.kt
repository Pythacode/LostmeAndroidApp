package org.nathanaelle.lostme

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.ComponentActivity
import android.content.Context
import android.text.Editable
import android.widget.Spinner
import okhttp3.*
import org.json.JSONArray
import java.io.IOException
import org.nathanaelle.lostme.BuildConfig
import android.text.TextWatcher
import android.util.Log
import android.widget.ArrayAdapter
import org.json.JSONObject

const val BASE_URL = "https://lostme.nathanaelle.org/"

fun pickRandomWord(context: Context): String {
    val words = context.resources.openRawResource(R.raw.names)
        .bufferedReader()
        .use { reader ->
            reader.readLines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
    return words.random()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val nameText = findViewById<EditText>(R.id.name)
        val looserSpinner = findViewById<Spinner>(R.id.looser)
        val button = findViewById<Button>(R.id.submit)
        val messageText = findViewById<TextView>(R.id.messageText)

        val items = mutableListOf("Tous le monde")

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, items)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        looserSpinner.adapter = adapter

        nameText.hint = pickRandomWord(this)

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "LostMe/${BuildConfig.VERSION_NAME}")
                    .build()
                chain.proceed(request)
            }
            .build()

        val request = Request.Builder()
            .url("https://lostme.nathanaelle.org/api/v0/get_users.php")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                val resBody = response.body?.string().orEmpty().trim()
                Log.d("LostMe", "Longueur : ${resBody.length}")
                Log.d("LostMe", "Chars : ${resBody.map { it.code }}")
                runOnUiThread {
                    if (response.isSuccessful) {
                        try {
                            val names = JSONArray(resBody)
                            for (i in 0 until names.length()) {
                                adapter.add(names.getString(i))
                            }
                            adapter.notifyDataSetChanged()
                        } catch (e: Exception) {
                            messageText.text = "Erreur JBSON : ${e.message} ${resBody}"
                        }
                    } else {
                        messageText.text = "Erreur ${response.code}"
                    }
                }
            }

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    messageText.text = "Réseau : ${e.message}"
                }
            }
        })

        nameText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val name = if (s?.toString().orEmpty() != "") {s?.toString().orEmpty()} else {"Quelqu'un"}
                messageText.text = getString(R.string.lost, name)
            }
        })

        button.setOnClickListener {
            messageText.text = "Bouton cliqué — valeur : ${nameText.text.toString()}"
        }
    }

    /*

    private fun getUserList() {
        val request = Request.Builder()
            .url("${BASE_URL}get_users.php")
            .get()
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string().orEmpty()
                runOnUiThread {
                    try {
                        val names = JSONArray(body)
                        val list = (0 until names.length()).map { names.getString(it) }
                        messageText.text = list.joinToString(", ")
                    } catch (e: Exception) {
                        messageText.text = "Erreur : ${e.message}"
                    }
                }
            }

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    messageText.text = "Réseau : ${e.message}"
                }
            }
        })
    }
    */
}