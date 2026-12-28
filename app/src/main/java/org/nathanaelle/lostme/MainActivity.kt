package org.nathanaelle.lostme

import android.app.AlertDialog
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
import android.widget.Toast
import androidx.core.content.ContextCompat
import org.json.JSONObject
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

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
            .url("${BASE_URL}api/v0/get_users.php")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onResponse(call: Call, response: Response) {
                val resBody = response.body?.string().orEmpty().trim()
                runOnUiThread {
                    if (response.isSuccessful) {
                        try {
                            val names = JSONArray(resBody)
                            for (i in 0 until names.length()) {
                                adapter.add(names.getString(i))
                            }
                            adapter.notifyDataSetChanged()
                        } catch (e: Exception) {
                            Toast.makeText(
                                this@MainActivity,
                                getString(
                                    R.string.error,
                                    e.message
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            getString(
                                R.string.error,
                                response.code.toString()
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    Toast.makeText(
                        this@MainActivity,
                        getString(
                            R.string.error,
                            e.message
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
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
            button.isEnabled = false
            button.setBackgroundColor(ContextCompat.getColor(this, R.color.backgroundColorSecondary))

            val name = nameText.text.toString()
            val looser = looserSpinner.selectedItem as? String
            val url = "${BASE_URL}api/v0/send_message.php"
                .toHttpUrl()
                .newBuilder()
                .build()

            val json = JSONObject()
                .put("name", if (name != "") {name} else {"Quelqu'un"})
                .put("looser", if (looser == "Tous le monde") {""} else {looser})

            val body = json.toString().toRequestBody(
                "application/json; charset=utf-8".toMediaType()
            )

            val request = Request.Builder()
                .url(url)
                .post(body)
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    val resBody = response.body?.string().orEmpty().trim()
                    runOnUiThread {
                        if (response.isSuccessful) {
                                AlertDialog.Builder(this@MainActivity)
                                    .setTitle(getString(R.string.succes))
                                    .setMessage(getString(R.string.message_send))
                                    .setPositiveButton("OK", null)
                                    .show()

                                button.isEnabled = false
                                button.setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.backgroundColor))
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                getString(
                                    R.string.error,
                                    response.code.toString()
                                ),
                                Toast.LENGTH_SHORT
                            ).show()

                            button.isEnabled = false
                            button.setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.backgroundColor))
                        }
                    }
                }

                override fun onFailure(call: Call, e: IOException) {
                    runOnUiThread {
                        Toast.makeText(
                            this@MainActivity,
                            getString(
                                R.string.error,
                                e.message
                            ),
                            Toast.LENGTH_SHORT
                        ).show()

                        button.isEnabled = false
                        button.setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.backgroundColor))
                    }
                }
            })
        }
    }
}