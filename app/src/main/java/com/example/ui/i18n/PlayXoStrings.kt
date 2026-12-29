package com.example.ui.i18n

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    BN("bn", "বাংলা")
}

data class PlayXoStrings(
    val isBn: Boolean
) {
    // 4-Tab PLAYit Navigation
    val video get() = if (isBn) "ভিডিও" else "Video"
    val music get() = if (isBn) "মিউজিক" else "Music"
    val tools get() = if (isBn) "টুলস" else "Tools"
    val me get() = if (isBn) "আমি" else "Me"

    val home get() = video
    val videos get() = video
    val vault get() = if (isBn) "প্রাইভেট" else "Private"

    val importVideo get() = if (isBn) "ভিডিও যোগ" else "Add Video"
    val addFolder get() = if (isBn) "ফোল্ডার স্ক্যান" else "Add Folder"
    val importAudio get() = if (isBn) "অডিও যোগ" else "Add Audio"
    val browseFiles get() = if (isBn) "ফাইল ব্রাউজ" else "Browse Files"
    val streamUrl get() = if (isBn) "স্ট্রিম URL" else "Stream URL"
    val videoToAudio get() = if (isBn) "ভিডিও→অডিও" else "Video → MP3"

    val continueWatching get() = if (isBn) "সাম্প্রতিক প্লে" else "Recently Played"
    val quickTools get() = if (isBn) "দ্রুত টুলস" else "Quick Tools"
    val searchHint get() = if (isBn) "ভিডিও, গান বা ফোল্ডার খুঁজুন..." else "Search videos, tracks, folders..."

    val allVideos get() = if (isBn) "সব ভিডিও" else "All Videos"
    val folders get() = if (isBn) "ফোল্ডার" else "Folders"
    val favorites get() = if (isBn) "পছন্দের" else "Favorites"
    val playlists get() = if (isBn) "প্লেলিস্ট" else "Playlists"
    val tracks get() = if (isBn) "গান" else "Tracks"
    val artists get() = if (isBn) "শিল্পী" else "Artists"
    val albums get() = if (isBn) "অ্যালবাম" else "Albums"
    val converted get() = if (isBn) "কনভার্টেড" else "Converted"

    val sortRecent get() = if (isBn) "সাম্প্রতিক" else "Recent"
    val sortName get() = if (isBn) "নাম" else "Name"
    val sortDuration get() = if (isBn) "সময়" else "Duration"
    val sortSize get() = if (isBn) "সাইজ" else "Size"

    val equalizer get() = if (isBn) "ইকুয়ালাইজার" else "Equalizer"
    val equalizerDesc get() = if (isBn) "৫-ব্যান্ড সাউন্ড ও ব্যাস বুস্ট" else "5-band tone & bass boost"
    val converterDesc get() = if (isBn) "ভিডিও থেকে M4A অডিও বের করুন" else "Extract lossless M4A track"
    val streamDesc get() = if (isBn) "সরাসরি MP4 / HLS লিংক চালান" else "Play direct MP4 / HLS links"
    val sleepTimer get() = if (isBn) "স্লিপ টাইমার" else "Sleep Timer"
    val sleepTimerDesc get() = if (isBn) "নির্দিষ্ট সময় পর অটো-পজ" else "Auto-pause playback timer"

    val emptyLibraryTitle get() = if (isBn) "এখনো কোনো ভিডিও পাওয়া যায়নি" else "No videos found yet"
    val emptyLibrarySubtitle get() = if (isBn) "অটো-স্ক্যান চালু করুন অথবা 'ফাইল ব্রাউজ' দিয়ে ফোন থেকে যেকোনো ভিডিও বেছে নিন।" else "Allow Auto-Scan or use Browse Files to add MP4, MKV, FLV, or folders."
    val emptyAudioTitle get() = if (isBn) "এখনো কোনো অডিও পাওয়া যায়নি" else "No audio tracks yet"
    val emptyAudioSubtitle get() = if (isBn) "অটো-স্ক্যান চালু করুন অথবা 'ফাইল ব্রাউজ' দিয়ে MP3/M4A গান যোগ করুন।" else "Allow Auto-Scan, browse MP3/M4A files, or convert any video."

    val privateVault get() = if (isBn) "প্রাইভেট ফোল্ডার" else "Private Folder"
    val createPin get() = if (isBn) "৪-সংখ্যার পিন তৈরি করুন" else "Create 4-Digit PIN"
    val enterPin get() = if (isBn) "আপনার ভল্ট পিন দিন" else "Enter Vault PIN"
    val confirmPin get() = if (isBn) "পিনটি আবার দিন" else "Confirm Your PIN"
    val pinHint get() = if (isBn) "আপনার ব্যক্তিগত ভিডিও নিরাপদে লুকিয়ে রাখুন" else "Keep personal videos locked in PlayX private storage"
    val wrongPin get() = if (isBn) "ভুল পিন, আবার চেষ্টা করুন" else "Incorrect PIN, try again"
    val lockNow get() = if (isBn) "লক করুন" else "Lock"
    val addPrivateVideo get() = if (isBn) "ভিডিও লুকান" else "Hide Video"

    val settings get() = if (isBn) "সেটিংস" else "Settings"
    val language get() = if (isBn) "ভাষা / Language" else "Language / ভাষা"
    val defaultSpeed get() = if (isBn) "ডিফল্ট স্পিড" else "Default Playback Speed"
    val autoResume get() = if (isBn) "অটো-রিজিউম প্লেব্যাক" else "Auto-Resume Playback"
    val autoResumeDesc get() = if (isBn) "ভিডিও যেখান থেকে থেমেছিল সেখান থেকে চালু" else "Continue videos from your last saved position"
    val clearHistory get() = if (isBn) "প্লেব্যাক হিস্ট্রি মুছুন" else "Clear Watch History"
    val changePin get() = if (isBn) "ভল্ট পিন পরিবর্তন" else "Change Vault PIN"
    val createPlaylist get() = if (isBn) "নতুন প্লেলিস্ট" else "New Playlist"

    val autoScanTitle get() = if (isBn) "অটো ভিডিও ও অডিও স্ক্যান" else "Auto-Detect Videos & Music"
    val autoScanDesc get() = if (isBn) "অনুমতি দিলে ফোনের সব ভিডিও ও গান নিজে থেকেই এখানে চলে আসবে।" else "Allow media access so PlayX auto-finds every video & audio folder."
    val allowAutoScan get() = if (isBn) "অটো স্ক্যান চালু" else "Allow Auto-Scan"
    val rescanNow get() = if (isBn) "রিস্ক্যান" else "Rescan"
    val scanning get() = if (isBn) "স্ক্যান হচ্ছে..." else "Scanning..."
    val cleaner get() = if (isBn) "ক্লিনার" else "Cleaner"
    val gestures get() = if (isBn) "জেসচার" else "Gestures"
    val audioMode get() = if (isBn) "অডিও মোড" else "Audio Mode"

    // In-player controls
    val nightMode get() = if (isBn) "নাইট মোড" else "Night Mode"
    val zoom get() = if (isBn) "জুম" else "Zoom"
    val speed get() = if (isBn) "স্পিড" else "Speed"
    val timer get() = if (isBn) "টাইমার" else "Timer"
    val mute get() = if (isBn) "মিউট" else "Mute"
    val unmute get() = if (isBn) "আনমিউট" else "Unmute"
    val mirror get() = if (isBn) "মিরর" else "Mirror"
    val aspect get() = if (isBn) "আসপেক্ট" else "Aspect"
    val subtitles get() = if (isBn) "সাবটাইটেল" else "Subtitles"
    val abLoop get() = if (isBn) "A-B লুপ" else "A-B Loop"
    val repeat get() = if (isBn) "রিপিট" else "Repeat"
    val rotate get() = if (isBn) "রোটেট" else "Rotate"
    val lock get() = if (isBn) "লক" else "Lock"
    val toAudio get() = if (isBn) "টু অডিও" else "To Audio"
    val pipWindow get() = if (isBn) "PiP মোড" else "PiP"
    val brightness get() = if (isBn) "ব্রাইটনেস" else "Brightness"
    val bassBoost get() = if (isBn) "ব্যাস বুস্ট" else "Bass Boost"
    val reset get() = if (isBn) "রিসেট" else "Reset"
    val converting get() = if (isBn) "অডিও বের হচ্ছে..." else "Extracting M4A..."
    val intensity get() = if (isBn) "তীব্রতা" else "Intensity"
    val allPlayerTools get() = if (isBn) "ভিডিও অপশন" else "Video Options"
    val screenshot get() = if (isBn) "স্ক্রিনশট" else "Screenshot"
    val audioTrack get() = if (isBn) "অডিও ট্র্যাক" else "Audio Track"
    val subtitleSettings get() = if (isBn) "সাবটাইটেল সেটিংস" else "Subtitle Settings"
    val subtitleSize get() = if (isBn) "ফন্ট সাইজ" else "Text Size"
    val subtitleSync get() = if (isBn) "সিঙ্ক অফসেট" else "Sync Offset"
    val videoInfo get() = if (isBn) "ভিডিও তথ্য" else "Video Info"
    val share get() = if (isBn) "শেয়ার" else "Share"
    val rename get() = if (isBn) "রিনেম" else "Rename"
    val trimVideo get() = if (isBn) "ভিডিও কাটা" else "Video Cutter"
    val trimDesc get() = if (isBn) "লসলেস MP4 ক্লিপ ট্রিম করুন" else "Trim & save lossless MP4 clip"
}
