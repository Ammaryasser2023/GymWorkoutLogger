// Agentic Support: AI Coach Screen (chat with the LLM that controls the app)
package com.example.gymworkoutlogger.ui.assistant

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.example.gymworkoutlogger.R
import com.example.gymworkoutlogger.data.ai.AgentScreen
import com.example.gymworkoutlogger.databinding.FragmentAssistantBinding
import com.example.gymworkoutlogger.ui.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class AssistantFragment : Fragment() {

    private var _binding: FragmentAssistantBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AssistantViewModel by viewModels {
        ViewModelFactory.getInstance(requireContext())
    }

    private lateinit var chatAdapter: ChatAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAssistantBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter()
        binding.rvChat.adapter = chatAdapter
    }

    private fun setupListeners() {
        binding.btnSend.setOnClickListener {
            val prompt = binding.etPrompt.text.toString()
            if (prompt.isNotBlank()) {
                binding.etPrompt.text?.clear()
                viewModel.sendMessage(prompt)
            }
        }

        binding.btnClearChat.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Clear Chat")
                .setMessage("Delete the whole conversation with your AI coach?")
                .setPositiveButton("Clear") { _, _ -> viewModel.clearChat() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { list ->
                        chatAdapter.submitList(list) {
                            if (list.isNotEmpty()) binding.rvChat.scrollToPosition(list.size - 1)
                        }
                        binding.layoutEmptyChat.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                        binding.rvChat.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
                    }
                }
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.progressChat.visibility = if (loading) View.VISIBLE else View.GONE
                        binding.btnSend.isEnabled = !loading
                        binding.btnSend.alpha = if (loading) 0.5f else 1f
                    }
                }
                launch {
                    viewModel.navigationEvents.collect { screen -> navigateTo(screen) }
                }
            }
        }
    }

    private fun navigateTo(screen: AgentScreen) {
        val navController = findNavController()
        val topLevelOptions = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.dashboardFragment, false)
            .build()

        when (screen) {
            AgentScreen.HOME -> navController.navigate(R.id.dashboardFragment, null, topLevelOptions)
            AgentScreen.EXERCISES -> navController.navigate(R.id.exerciseLibraryFragment, null, topLevelOptions)
            AgentScreen.HISTORY -> navController.navigate(R.id.workoutHistoryFragment, null, topLevelOptions)
            AgentScreen.PROFILE -> navController.navigate(R.id.profileFragment, null, topLevelOptions)
            AgentScreen.ACTIVE_WORKOUT ->
                navController.navigate(R.id.activeWorkoutFragment, bundleOf("sessionId" to -1L))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
