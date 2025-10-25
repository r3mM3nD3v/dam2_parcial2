import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.dam2.parcial2.R
import com.google.firebase.firestore.FirebaseFirestore


class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val db = FirebaseFirestore.getInstance()

        val testData = mapOf(
            "usuario" to "Roman",
            "mensaje" to "Conexión Firestore lista 🚀",
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("pruebas").document("conexion")
            .set(testData)
            .addOnSuccessListener {
                Toast.makeText(this, "Conectado a Firestore 🎉", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e: Exception ->  // tipa el parámetro
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
