package com.test.belajarcoroutine

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.annotation.Keep
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.test.belajarcoroutine.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.test.belajarcoroutine.Comment
import retrofit2.Retrofit
import retrofit2.await
import retrofit2.awaitResponse
import retrofit2.converter.gson.GsonConverterFactory
import kotlin.system.measureTimeMillis

@Keep
data class Person(
    val name: String = "",
    val age: Int = -1
)

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    val BASE_URL = "https://jsonplaceholder.typicode.com"

    val TAG = "MainActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // error delay because cant use in coroutine
//        delay(5000L)
//        doNetworkCall();

        GlobalScope.launch {
            // Jika apk diclose sebelum fungsi ini dieksekusi maka hanya menampilkan log Hello from thread
            Log.d(TAG, "Coroutine says hello from thread ${Thread.currentThread().name}")
            // delay hanya dapat digunakan pada function thread jika diluar fungsi ini error
            delay(5000L)

            val networkCallAnswer = doNetworkCall();
            val networkCallAnswer2 = doNetworkCall2();
            Log.d(TAG, networkCallAnswer)
            Log.d(TAG, networkCallAnswer2)
        }

        Log.d(TAG, "Hello from thread ${Thread.currentThread().name}")

        // Coroutine contexts
        // Dispatchers.IO untuk data operations networking writing to database
        // Dispatchers.Default untuk data compleks dan calculations example 10.000 element in main thread
        // Dispatchers.Unconfined untuk Unconfined thread dan tetap di thread sampai function resume
        GlobalScope.launch (Dispatchers.IO) {
            Log.d(TAG, "Starting coroutine in thread ${Thread.currentThread().name}")
            val answer = doNetworkCall()
            withContext(Dispatchers.Main) {
                Log.d(TAG, "Setting text in thread ${Thread.currentThread().name}")
                binding.tvDummy.text = answer
            }
        }

        Log.d(TAG, "Before runBlocking")
        runBlocking {
            launch(Dispatchers.IO) {
                delay(3000L)
                Log.d(TAG, "Finsihed IO coroutine 1")
            }

            launch(Dispatchers.IO) {
                delay(3000L)
                Log.d(TAG, "Finsihed IO coroutine 2")
            }

            Log.d(TAG, "Start of runBlocking")
            delay(5000L)
            Log.d(TAG, "End of runBlocking")
        }
        Log.d(TAG, "After runBlocking")


        val job = GlobalScope.launch(Dispatchers.Default) {
            repeat(5){
                Log.d(TAG, "Coroutine is still working...")
                delay(1000L)
            }
        }

        val jobCalculation = GlobalScope.launch (Dispatchers.Default){
            Log.d(TAG, "Starting Long running calculation...")
            withTimeout(3000L){
                for (i in 30..40){
                    if (isActive){
                        Log.d(TAG, "Result for i = $i: ${fib(i)}")
                    }
                }
            }

            Log.d(TAG, "Ending long running calculation...")
        }

        runBlocking { 
            job.join()
            delay(2000L)
            job.cancel()
            Log.d(TAG, "Main Thread is Continuing...")

            delay(2000L)
            jobCalculation.cancel()
            Log.d(TAG, "Canceled job!")
        }

//        ---------------------------------------------------------------------------------------------

        GlobalScope.launch(Dispatchers.IO) {
            val time = measureTimeMillis {
//                CARA 1 (Request time 6s)
//                val answer1 = networkCall1()
//                val answer2 = networkCall2()

//                CARA 2 BAD Practice (Request time 3s)
//                var answer1: String? = null
//                var answer2: String? = null
//                val job1 = launch { answer1 = networkCall1() }
//                val job2 = launch { answer2 = networkCall2() }
//                job1.join()
//                job2.join()

//                Log.d(TAG, "Answer1 is $answer1")
//                Log.d(TAG, "Answer2 is $answer2")

//                CARA 3 (Request time 3s)
                val answer1 = async { networkCall1() }
                val answer2 = async { networkCall2() }

                Log.d(TAG, "Answer1 is ${answer1.await()}")
                Log.d(TAG, "Answer2 is ${answer2.await()}")
            }
            Log.d(TAG, "Requests took $time ms.")
        }

//        ---------------------------------------------------------------------------------------------

            binding.btnStartActivity.setOnClickListener {
                // Cara 1 tidak di destroy tetap jalan coroutine di main walau sudah pindah activity
//                GlobalScope.launch {
//                    while (true){
//                        delay(1000L)
//                        Log.d(TAG, "Still running...")
//                    }
//                }

                // Cara 2
                lifecycleScope.launch {
                    while (true){
                        delay(1000L)
                        Log.d(TAG, "Still running...")
                    }
                }

                GlobalScope.launch {
                    delay(5000L)
                    Intent(this@MainActivity, SecondActivity::class.java).also {
                        startActivity(it)
                        finish()
                    }
                }
            }

        //        ---------------------------------------------------------------------------------------------

//        getUser1 { user1 ->
//            getUser2{
//                user2 ->
//                getMessages{ messages ->
//                    // construct our chat object
//                }
//            }
//        }

        // NOTE Firestore
//        Database -> rules
//        rules_version = '2';
//        service cloud.firestore {
//            match /databases/{database}/documents {
//                match /{document=**} {
//                    allow read, write: if true;
//                }
//            }
//        }

//        Authentication
//        Anonymous (Allow)

        val tutorialDocument = Firebase.firestore.collection("coroutines").document("tutorial")

        val peter = Person("Peter", 25)
        GlobalScope.launch(Dispatchers.IO){
            delay(3000L)

            Firebase.auth.signInAnonymously().await()

            // Write & Read data from Firestore
            tutorialDocument.set(peter).await()

            val person = tutorialDocument.get().await().toObject(Person::class.java)
            Log.d(TAG, "person: $person")

            // Switch to the Main thread for UI updates
            withContext(Dispatchers.Main) {
                binding.tvDataFireBase.text = person?.toString() ?: "No data found"
            }
        }

        // Check cara biasa tanpa coroutine
        tutorialDocument.get().addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    // Retrieve entire data map
                    val data = document.data

                    Log.d("Firestore", "Document data: $data")
                } else {
                    Log.d("Firestore", "No such document exists!")
                }
        }.addOnFailureListener { exception ->
            Log.d("Firestore", "Get failed with ", exception)
        }

//        ---------------------------------------------------------------------------------------------

        val api =  Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MyAPI::class.java);

        // Cara 1 UMUM
//        api.getComments().enqueue(object : Callback<List<Comment>> {
//            override fun onFailure(call: Call<List<Comment>>, t: Throwable) {
//                Log.d(TAG, "ERROR: $t")
//            }
//
//            override fun onResponse(call: Call<List<Comment>>, response: Response<List<Comment>>) {
//                if (response.isSuccessful) {
//                    response.body()?.let { comments ->
//                        for (comment in comments) {
//                            Log.d(TAG, comment.toString())
//                        }
//                    }
//                }
//            }
//        })

        // Cara 2 dengan Coroutine Simple and Clean Code
        GlobalScope.launch(Dispatchers.IO) {
            // tanpa bisa handle error API
//            val comments = api.getComments().await()

            // handle error API jika format interface fun getComments(): Call<List<Comment>>
//            val response = api.getComments().awaitResponse()

            val response = api.getComments()
            if (response.isSuccessful){
                for (comment in response.body()!!) {
                    Log.d(TAG, comment.toString())
                }
            }
        }

    }

    suspend fun doNetworkCall() : String {
        delay(3000L)
        return "This is the answer"
    }

    suspend fun doNetworkCall2() : String {
        delay(3000L)
        return "This is the answer"
    }

    fun fib(n: Int): Long {
        return if (n == 0) 0
        else if (n == 1) 1
        else fib(n - 1) + fib(n - 2)
    }

    suspend fun networkCall1(): String {
        delay(3000L)
        return "Answer 1"
    }

    suspend fun networkCall2(): String {
        delay(3000L)
        return "Answer 2"
    }
}