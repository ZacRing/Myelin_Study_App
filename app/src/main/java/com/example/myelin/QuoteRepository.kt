package com.example.myelin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

//gets the quote of the day from the internet
class QuoteRepository {

    //calling an api is network work so it uses dispatchers io
    suspend fun getQuoteOfTheDay(): Quote = withContext(Dispatchers.IO) {
        val quotes = RetrofitInstance.api.getQuoteOfTheDay()
        quotes[0] //the first and only quote in the list
    }
}