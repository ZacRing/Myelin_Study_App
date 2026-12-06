package com.example.myelin

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

//one quote from the zenquotes api q is the quote and a is the author
//the names have to match the json the api sends back
data class Quote(
    val q: String = "",
    val a: String = ""
)

//what the api can do we only need the quote of the day
interface QuoteApi {
    @GET("today")
    suspend fun getQuoteOfTheDay(): List<Quote> //the api sends back a list with one quote in it
}

//sets up retrofit once so the whole app shares it
object RetrofitInstance {
    private const val BASE_URL = "https://zenquotes.io/api/"

    val api: QuoteApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()) //turns the json into quote objects
            .build()
            .create(QuoteApi::class.java)
    }
}

//quotes stored in the app in case theres no internet
val backupQuotes = listOf(
    Quote("I think, therefore I am.", "René Descartes"),
    Quote("Doubt is the origin of wisdom.", "René Descartes"),
    Quote("The only true wisdom is in knowing you know nothing.", "Socrates"),
    Quote("Learning never exhausts the mind.", "Leonardo da Vinci"),
    Quote("An investment in knowledge pays the best interest.", "Benjamin Franklin"),
    Quote("It does not matter how slowly you go as long as you do not stop.", "Confucius"),
    Quote("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant")
)

