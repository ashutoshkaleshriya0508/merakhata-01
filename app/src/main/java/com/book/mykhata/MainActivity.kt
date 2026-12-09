
package com.book.mykhata

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.book.mykhata.databinding.ActivityMainBinding
import com.book.mykhata.presentation.ui.bottomsheet.AddPersonBottomSheet
import com.book.mykhata.presentation.ui.fragments.TransactionsFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Load Transactions Fragment
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(
                    R.id.transactionsContainer,
                    TransactionsFragment()
                )
                .commit()
        }

        binding.btnAddPerson.setOnClickListener {
            AddPersonBottomSheet().show(
                supportFragmentManager,
                "AddPersonBottomSheet"
            )
        }
    }
}
