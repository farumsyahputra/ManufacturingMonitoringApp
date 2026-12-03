package id.ac.praktikum.monitoringproduksi.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ApiService {
    @GET("api/health")
    suspend fun getHealth(): HealthResponse

    @GET("api/dashboard")
    suspend fun getDashboard(@Query("date") date: String): DashboardResponse

    @GET("api/lines")
    suspend fun getLines(@Query("date") date: String): List<LineSummary>

    @GET("api/lines/{id}/machines")
    suspend fun getMachines(
        @Path("id") lineId: Int,
        @Query("date") date: String
    ): List<MachineItem>

    @GET("api/production")
    suspend fun getProduction(
        @Query("date") date: String? = null,
        @Query("line_id") lineId: Int? = null,
        @Query("machine_id") machineId: Int? = null,
        @Query("shift") shift: Int? = null
    ): List<ProductionRecord>

    @POST("api/production")
    suspend fun createProduction(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ProductionRecord

    @PUT("api/production/{id}")
    suspend fun updateProduction(
        @Path("id") id: Int,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ProductionRecord

    @DELETE("api/production/{id}")
    suspend fun deleteProduction(@Path("id") id: Int): Response<Unit>

    @GET("api/problems")
    suspend fun getProblems(
        @Query("date") date: String? = null,
        @Query("line_id") lineId: Int? = null,
        @Query("machine_id") machineId: Int? = null,
        @Query("shift") shift: Int? = null,
        @Query("status") status: String? = null
    ): List<ProblemRecord>

    @POST("api/problems")
    suspend fun createProblem(
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ProblemRecord

    @PUT("api/problems/{id}")
    suspend fun updateProblem(
        @Path("id") id: Int,
        @Body body: Map<String, @JvmSuppressWildcards Any?>
    ): ProblemRecord

    @DELETE("api/problems/{id}")
    suspend fun deleteProblem(@Path("id") id: Int): Response<Unit>

    @Streaming
    @GET("api/problems/{id}/photo")
    suspend fun getProblemPhoto(@Path("id") id: Int): ResponseBody
}
