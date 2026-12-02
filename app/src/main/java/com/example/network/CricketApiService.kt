package com.example.network

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface CricApiService {
  @GET("currentMatches")
  suspend fun getCurrentMatches(
    @Query("apikey") apiKey: String,
    @Query("offset") offset: Int = 0,
  ): Response<ResponseBody>

  @GET("match_scorecard")
  suspend fun getMatchScorecard(
    @Query("apikey") apiKey: String,
    @Query("id") matchId: String,
  ): Response<ResponseBody>

  @GET("match_info")
  suspend fun getMatchInfo(
    @Query("apikey") apiKey: String,
    @Query("id") matchId: String,
  ): Response<ResponseBody>

  @GET("players")
  suspend fun searchPlayers(
    @Query("apikey") apiKey: String,
    @Query("offset") offset: Int = 0,
    @Query("search") query: String,
  ): Response<ResponseBody>

  @GET("players_info")
  suspend fun getPlayerInfo(
    @Query("apikey") apiKey: String,
    @Query("id") playerId: String,
  ): Response<ResponseBody>
}

interface EspnCricketService {
  @GET
  suspend fun getScorepanel(
    @Url url: String = "https://site.web.api.espn.com/apis/site/v2/sports/cricket/scorepanel"
  ): Response<ResponseBody>

  @GET("https://site.web.api.espn.com/apis/site/v2/sports/cricket/{seriesId}/summary")
  suspend fun getMatchSummary(
    @Path("seriesId") seriesId: String,
    @Query("event") eventId: String,
  ): Response<ResponseBody>

  @GET("https://site.web.api.espn.com/apis/common/v3/search")
  suspend fun searchPlayers(
    @Query("sport") sport: String = "cricket",
    @Query("type") type: String = "player",
    @Query("query") query: String,
    @Query("limit") limit: Int = 25,
  ): Response<ResponseBody>

  @GET
  suspend fun getAthleteOverview(@Url url: String): Response<ResponseBody>
}

object CricketNetworkModule {
  private const val CRIC_API_BASE_URL = "https://api.cricapi.com/v1/"

  private val loggingInterceptor =
    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }

  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .addInterceptor { chain ->
        val request =
          chain
            .request()
            .newBuilder()
            .header(
              "User-Agent",
              "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36",
            )
            .header("Accept", "application/json")
            .build()
        chain.proceed(request)
      }
      .addInterceptor(loggingInterceptor)
      .build()
  }

  val cricApiService: CricApiService by lazy {
    Retrofit.Builder()
      .baseUrl(CRIC_API_BASE_URL)
      .client(okHttpClient)
      .build()
      .create(CricApiService::class.java)
  }

  val espnCricketService: EspnCricketService by lazy {
    Retrofit.Builder()
      .baseUrl("https://site.web.api.espn.com/")
      .client(okHttpClient)
      .build()
      .create(EspnCricketService::class.java)
  }
}
