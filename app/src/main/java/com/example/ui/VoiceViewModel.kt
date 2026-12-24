package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiConversationRepository
import com.example.data.AvatarMood
import com.example.data.AvatarStyle
import com.example.data.BotCustomization
import com.example.data.BotPreferences
import com.example.data.BotPreset
import com.example.data.LanguageOption
import com.example.data.LiveSessionMode
import com.example.data.PhysicsCharacter
import com.example.data.SystemVoiceInfo
import com.example.data.VoiceCatalog
import com.example.data.VoiceModelProfile
import com.example.data.VoiceSpeechEngine
import com.example.data.VoiceTurnMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "VoiceViewModel"

class VoiceViewModel(application: Application) : AndroidViewModel(application) {
    private val aiRepo = AiConversationRepository()
    private val botPrefs = BotPreferences(application)

    val customization: StateFlow<BotCustomization> = botPrefs.customization.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BotCustomization(),
    )

    val savedPresets: StateFlow<List<BotPreset>> = botPrefs.savedPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    private val _showCustomizeSheet = MutableStateFlow(false)
    val showCustomizeSheet: StateFlow<Boolean> = _showCustomizeSheet.asStateFlow()

    private val _sessionMode = MutableStateFlow(LiveSessionMode.VOICE)
    val sessionMode: StateFlow<LiveSessionMode> = _sessionMode.asStateFlow()

    private val _avatarStyle = MutableStateFlow(AvatarStyle.MODE_2D)
    val avatarStyle: StateFlow<AvatarStyle> = _avatarStyle.asStateFlow()

    private val _selectedCharacter = MutableStateFlow(VoiceCatalog.characters.first())
    val selectedCharacter: StateFlow<PhysicsCharacter> = _selectedCharacter.asStateFlow()

    private val _selectedVoice = MutableStateFlow(
        VoiceCatalog.findVoiceById(VoiceCatalog.characters.first().defaultVoiceId)
    )
    val selectedVoice: StateFlow<VoiceModelProfile> = _selectedVoice.asStateFlow()

    private val _selectedSystemVoice = MutableStateFlow<String?>(null)
    val selectedSystemVoice: StateFlow<String?> = _selectedSystemVoice.asStateFlow()

    private val _systemVoices = MutableStateFlow<List<SystemVoiceInfo>>(emptyList())
    val systemVoices: StateFlow<List<SystemVoiceInfo>> = _systemVoices.asStateFlow()

    private val _avatarMood = MutableStateFlow(AvatarMood.IDLE)
    val avatarMood: StateFlow<AvatarMood> = _avatarMood.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _messages = MutableStateFlow<List<VoiceTurnMessage>>(
        listOf(
            VoiceTurnMessage(
                isUser = false,
                text = VoiceCatalog.characters.first().greeting,
                characterId = VoiceCatalog.characters.first().id,
                voiceLabel = VoiceCatalog.findVoiceById(VoiceCatalog.characters.first().defaultVoiceId).name,
            )
        )
    )
    val messages: StateFlow<List<VoiceTurnMessage>> = _messages.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _isLiveActive = MutableStateFlow(false)
    val isLiveActive: StateFlow<Boolean> = _isLiveActive.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private var currentLanguage = LanguageOption("en", "English", "English")
    private var replyJob: Job? = null
    private var autoListenJob: Job? = null

    private val speechEngine = VoiceSpeechEngine(
        context = application,
        onRmsLevel = { lvl -> _audioLevel.value = lvl },
        onPartialTranscript = { text -> _partialTranscript.value = text },
        onFinalTranscript = { text ->
            _partialTranscript.value = ""
            if (_avatarMood.value == AvatarMood.LISTENING) {
                sendMessage(text, currentLanguage)
            }
        },
        onListenError = { err ->
            _errorBanner.value = err
            if (_avatarMood.value == AvatarMood.LISTENING) {
                _avatarMood.value = AvatarMood.IDLE
            }
            if (_isLiveActive.value && !_isMuted.value) {
                // Avoid tight error loops if recognition service is absent
                if (!err.contains("unavailable", ignoreCase = true) &&
                    !err.contains("permission", ignoreCase = true)
                ) {
                    scheduleLiveRelisten(delayMs = 1500L)
                } else {
                    _isLiveActive.value = false
                }
            }
        },
        onSpeakingStarted = {
            _avatarMood.value = AvatarMood.SPEAKING
        },
        onSpeakingFinished = {
            if (_avatarMood.value == AvatarMood.SPEAKING) {
                _avatarMood.value = AvatarMood.IDLE
            }
            if (_isLiveActive.value && !_isMuted.value) {
                scheduleLiveRelisten(delayMs = 450L)
            }
        },
        onVoicesLoaded = { voices ->
            _systemVoices.value = voices
        },
    )

    init {
        viewModelScope.launch {
            val saved = botPrefs.customization.first()
            _avatarStyle.value = saved.defaultAvatarStyle
            val character = _selectedCharacter.value
            val currentMsgs = _messages.value
            if (currentMsgs.size == 1 && !currentMsgs.first().isUser) {
                _messages.value = listOf(
                    currentMsgs.first().copy(text = saved.effectiveGreeting(character))
                )
            }
        }
    }

    fun syncLanguage(lang: LanguageOption) {
        currentLanguage = lang
    }

    fun setSessionMode(mode: LiveSessionMode) {
        if (mode != LiveSessionMode.LIVE && _isLiveActive.value) {
            stopLiveSession()
        }
        _sessionMode.value = mode
    }

    fun setAvatarStyle(style: AvatarStyle) {
        _avatarStyle.value = style
    }

    fun openCustomizeSheet(show: Boolean) {
        _showCustomizeSheet.value = show
    }

    fun saveCustomization(value: BotCustomization) {
        _avatarStyle.value = value.defaultAvatarStyle
        val character = _selectedCharacter.value
        val currentMsgs = _messages.value
        if (currentMsgs.size == 1 && !currentMsgs.first().isUser) {
            _messages.value = listOf(
                currentMsgs.first().copy(text = value.effectiveGreeting(character))
            )
        }
        viewModelScope.launch {
            botPrefs.save(value)
        }
    }

    fun applyPreset(preset: BotPreset) {
        saveCustomization(preset.settings)
    }

    fun savePreset(name: String, settings: BotCustomization) {
        viewModelScope.launch {
            botPrefs.savePreset(name, settings)
        }
    }

    fun deletePreset(id: String) {
        viewModelScope.launch {
            botPrefs.deletePreset(id)
        }
    }

    fun resetCustomization() {
        val defaults = BotCustomization()
        _avatarStyle.value = defaults.defaultAvatarStyle
        val character = _selectedCharacter.value
        val currentMsgs = _messages.value
        if (currentMsgs.size == 1 && !currentMsgs.first().isUser) {
            _messages.value = listOf(
                currentMsgs.first().copy(text = defaults.effectiveGreeting(character))
            )
        }
        viewModelScope.launch {
            botPrefs.reset()
        }
    }

    fun previewCustomVoice(draft: BotCustomization) {
        val character = _selectedCharacter.value
        val tunedVoice = draft.applyVoiceOverrides(_selectedVoice.value)
        speechEngine.speak(
            text = draft.effectiveGreeting(character),
            profile = tunedVoice,
            languageCode = currentLanguage.code,
            systemVoiceName = _selectedSystemVoice.value,
        )
    }

    fun selectCharacter(character: PhysicsCharacter) {
        stopAudioAndReply()
        _selectedCharacter.value = character
        _selectedVoice.value = VoiceCatalog.findVoiceById(character.defaultVoiceId)
        _selectedSystemVoice.value = null
        _errorBanner.value = null
        val custom = customization.value
        _messages.value = listOf(
            VoiceTurnMessage(
                isUser = false,
                text = custom.effectiveGreeting(character),
                characterId = character.id,
                voiceLabel = _selectedVoice.value.name,
            )
        )
    }

    fun selectVoiceProfile(profile: VoiceModelProfile) {
        _selectedVoice.value = profile
        _selectedSystemVoice.value = null
    }

    fun selectSystemVoice(voiceName: String?) {
        _selectedSystemVoice.value = voiceName
    }

    fun previewCurrentVoice() {
        val character = _selectedCharacter.value
        val custom = customization.value
        val voice = custom.applyVoiceOverrides(_selectedVoice.value)
        _errorBanner.value = null
        speechEngine.speak(
            text = custom.effectiveGreeting(character),
            profile = voice,
            languageCode = currentLanguage.code,
            systemVoiceName = _selectedSystemVoice.value,
        )
    }

    fun replayText(text: String) {
        val voice = customization.value.applyVoiceOverrides(_selectedVoice.value)
        speechEngine.speak(
            text = text,
            profile = voice,
            languageCode = currentLanguage.code,
            systemVoiceName = _selectedSystemVoice.value,
        )
    }

    fun startListening(language: LanguageOption) {
        currentLanguage = language
        _errorBanner.value = null
        autoListenJob?.cancel()
        replyJob?.cancel()
        speechEngine.stopSpeaking()
        _avatarMood.value = AvatarMood.LISTENING
        _partialTranscript.value = ""
        speechEngine.startListening(language.code)
    }

    fun stopListening() {
        speechEngine.stopListening()
        if (_avatarMood.value == AvatarMood.LISTENING) {
            _avatarMood.value = AvatarMood.IDLE
        }
    }

    fun startLiveSession(language: LanguageOption) {
        currentLanguage = language
        _sessionMode.value = LiveSessionMode.LIVE
        _isLiveActive.value = true
        _isMuted.value = false
        _errorBanner.value = null
        startListening(language)
    }

    fun stopLiveSession() {
        _isLiveActive.value = false
        _isMuted.value = false
        autoListenJob?.cancel()
        stopAudioAndReply()
    }

    fun toggleMute() {
        val newMuted = !_isMuted.value
        _isMuted.value = newMuted
        if (newMuted) {
            autoListenJob?.cancel()
            stopListening()
        } else if (_isLiveActive.value && _avatarMood.value == AvatarMood.IDLE) {
            startListening(currentLanguage)
        }
    }

    fun interruptSpeaking() {
        stopAudioAndReply()
        if (_isLiveActive.value && !_isMuted.value) {
            startListening(currentLanguage)
        }
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun sendMessage(rawText: String, language: LanguageOption) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        currentLanguage = language
        _errorBanner.value = null
        autoListenJob?.cancel()
        replyJob?.cancel()
        speechEngine.stopSpeaking()
        speechEngine.stopListening()

        val character = _selectedCharacter.value
        val custom = customization.value
        val voice = custom.applyVoiceOverrides(_selectedVoice.value)
        val historySnapshot = _messages.value
        _messages.value = historySnapshot + VoiceTurnMessage(isUser = true, text = trimmed)
        _streamingReply.value = ""
        _avatarMood.value = AvatarMood.THINKING

        replyJob = viewModelScope.launch {
            try {
                val reply = aiRepo.streamCharacterReply(
                    character = character,
                    language = language,
                    history = historySnapshot,
                    userMessage = trimmed,
                    customization = custom,
                ) { partial ->
                    _streamingReply.value = partial
                }
                _streamingReply.value = ""
                _messages.value = _messages.value + VoiceTurnMessage(
                    isUser = false,
                    text = reply,
                    characterId = character.id,
                    voiceLabel = voice.name,
                )
                if (custom.autoSpeakReplies || _isLiveActive.value) {
                    speechEngine.speak(
                        text = reply,
                        profile = voice,
                        languageCode = language.code,
                        systemVoiceName = _selectedSystemVoice.value,
                    )
                } else {
                    _avatarMood.value = AvatarMood.IDLE
                }
            } catch (e: CancellationException) {
                _streamingReply.value = ""
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Character reply failed", e)
                _streamingReply.value = ""
                _avatarMood.value = AvatarMood.IDLE
                _errorBanner.value = e.localizedMessage ?: "Unable to reach AI conversation service."
            }
        }
    }

    fun clearConversation() {
        stopAudioAndReply()
        val c = _selectedCharacter.value
        _messages.value = listOf(
            VoiceTurnMessage(
                isUser = false,
                text = customization.value.effectiveGreeting(c),
                characterId = c.id,
                voiceLabel = _selectedVoice.value.name,
            )
        )
    }

    private fun scheduleLiveRelisten(delayMs: Long) {
        autoListenJob?.cancel()
        autoListenJob = viewModelScope.launch {
            delay(delayMs)
            if (_isLiveActive.value && !_isMuted.value && _avatarMood.value == AvatarMood.IDLE) {
                startListening(currentLanguage)
            }
        }
    }

    private fun stopAudioAndReply() {
        replyJob?.cancel()
        replyJob = null
        _streamingReply.value = ""
        _partialTranscript.value = ""
        speechEngine.stopListening()
        speechEngine.stopSpeaking()
        _avatarMood.value = AvatarMood.IDLE
    }

    override fun onCleared() {
        super.onCleared()
        autoListenJob?.cancel()
        replyJob?.cancel()
        speechEngine.release()
    }
}
