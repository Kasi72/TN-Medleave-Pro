package com.example.domain

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GitHubUpdateCheckResult(
  val isSuccess: Boolean,
  val updateAvailable: Boolean,
  val hasDirectApkAsset: Boolean = false,
  val resolvedOwner: String,
  val resolvedRepo: String,
  val resolvedBranch: String,
  val currentInstalledVersion: String,
  val remoteVersionLabel: String,
  val latestCommitShaShort: String,
  val latestCommitMessage: String,
  val publishedAtFormatted: String,
  val directApkDownloadUrl: String,
  val releasePageUrl: String,
  val repoPageUrl: String = "",
  val actionsPageUrl: String = "",
  val releaseBody: String = "",
  val statusMessage: String
)

object GitHubAppUpdaterService {
  private const val PREFS_NAME = "github_ota_updater_prefs"
  private const val KEY_GITHUB_OWNER = "github_owner"
  private const val KEY_GITHUB_REPO = "github_repo"
  private const val KEY_GITHUB_BRANCH = "github_branch"
  private const val KEY_AUTO_CHECK_LAUNCH = "auto_check_on_launch"
  private const val KEY_LAST_SYNCED_SHA = "last_synced_commit_sha"
  private const val KEY_LAST_CHECK_SUMMARY = "last_check_summary"
  private const val KEY_LAST_DIRECT_APK_URL = "last_direct_apk_url"
  private const val KEY_LAST_SILENT_CHECK_EPOCH_MS = "last_silent_check_epoch_ms"
  private const val KEY_DISMISSED_REMOTE_ID = "dismissed_remote_id"
  private const val SILENT_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun getOwner(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_GITHUB_OWNER, "Kasi72") ?: "Kasi72"

  fun getRepo(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_GITHUB_REPO, "") ?: ""

  fun getBranch(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_GITHUB_BRANCH, "main") ?: "main"

  fun isAutoCheckOnLaunchEnabled(context: Context): Boolean =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_AUTO_CHECK_LAUNCH, true)

  fun setAutoCheckOnLaunchEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_AUTO_CHECK_LAUNCH, enabled)
      .apply()
  }

  fun getLastSyncedSha(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_LAST_SYNCED_SHA, "") ?: ""

  fun getLastCheckSummary(context: Context): String =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(
        KEY_LAST_CHECK_SUMMARY,
        "Installed v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Tap 'Sync GitHub' or 'Update App' to connect"
      ) ?: "Installed v${BuildConfig.VERSION_NAME}"

  fun getLastDirectApkUrl(context: Context): String {
    val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_LAST_DIRECT_APK_URL, "") ?: ""
    if (saved.isNotBlank() && !saved.contains("/raw/")) return saved
    val owner = getOwner(context).ifBlank { "Kasi72" }
    val repo = getRepo(context)
    return if (repo.isNotBlank()) {
      "https://github.com/$owner/$repo/releases"
    } else {
      "https://github.com/$owner?tab=repositories"
    }
  }

  /**
   * Normalizes user input in case the user pasted a full GitHub URL (e.g. "https://github.com/Kasi72/repo-name")
   * or "Kasi72/repo-name" into either the Owner or Repo text field.
   */
  private fun normalizeCoordinates(
    ownerInput: String,
    repoInput: String,
    branchInput: String
  ): Triple<String, String, String> {
    var owner = ownerInput.trim()
    var repo = repoInput.trim()
    val branch = branchInput.trim().ifBlank { "main" }

    fun extractFromUrlOrSlug(raw: String): Pair<String, String>? {
      val cleaned = raw
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .removePrefix("github.com/")
        .trim('/')
      val parts = cleaned.split("/").filter { it.isNotBlank() }
      return if (parts.size >= 2) {
        parts[0] to parts[1].removeSuffix(".git")
      } else {
        null
      }
    }

    extractFromUrlOrSlug(repo)?.let { (parsedOwner, parsedRepo) ->
      owner = parsedOwner
      repo = parsedRepo
    }
    extractFromUrlOrSlug(owner)?.let { (parsedOwner, parsedRepo) ->
      owner = parsedOwner
      if (repo.isBlank()) repo = parsedRepo
    }

    return Triple(owner.ifBlank { "Kasi72" }, repo.removeSuffix(".git"), branch)
  }

  fun saveGitHubCoordinates(
    context: Context,
    owner: String,
    repo: String,
    branch: String
  ) {
    val (cleanOwner, cleanRepo, cleanBranch) = normalizeCoordinates(owner, repo, branch)
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_GITHUB_OWNER, cleanOwner)
      .putString(KEY_GITHUB_REPO, cleanRepo)
      .putString(KEY_GITHUB_BRANCH, cleanBranch)
      .apply()
  }

  /**
   * Verifies via HTTP HEAD (with GET range fallback) that a candidate GitHub URL returns 200..299
   * rather than 404 Not Found. Prevents the app from ever opening a dead 404 URL.
   */
  private fun verifyUrlReturns200(url: String): Boolean {
    if (url.isBlank()) return false
    return try {
      val headReq = Request.Builder()
        .url(url)
        .head()
        .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
        .build()
      httpClient.newCall(headReq).execute().use { resp ->
        if (resp.isSuccessful) return true
        if (resp.code == 404) return false
      }
      val rangeReq = Request.Builder()
        .url(url)
        .get()
        .header("Range", "bytes=0-0")
        .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
        .build()
      httpClient.newCall(rangeReq).execute().use { resp ->
        resp.isSuccessful || resp.code == 206
      }
    } catch (_: Exception) {
      false
    }
  }

  suspend fun checkForUpdatesFromGitHub(
    context: Context,
    ownerInput: String,
    repoInput: String,
    branchInput: String
  ): GitHubUpdateCheckResult = withContext(Dispatchers.IO) {
    val (cleanOwner, initialRepo, initialBranch) = normalizeCoordinates(ownerInput, repoInput, branchInput)
    var cleanRepo = initialRepo
    var cleanBranch = initialBranch

    try {
      // 1. If repository name is blank (or if the saved repo returns 404), auto-discover the best repo for this GitHub user
      if (cleanRepo.isNotBlank()) {
        val repoCheckReq = Request.Builder()
          .url("https://api.github.com/repos/$cleanOwner/$cleanRepo")
          .header("Accept", "application/vnd.github+json")
          .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
          .build()
        httpClient.newCall(repoCheckReq).execute().use { resp ->
          if (resp.code == 404) {
            // Saved repo name doesn't exist under this owner; clear it so auto-discovery finds the active repo
            cleanRepo = ""
          } else if (resp.isSuccessful) {
            val repoJson = JSONObject(resp.body?.string().orEmpty())
            val defaultBr = repoJson.optString("default_branch", "")
            if (defaultBr.isNotBlank()) {
              cleanBranch = defaultBr
            }
          }
        }
      }

      if (cleanRepo.isBlank()) {
        val reposReq = Request.Builder()
          .url("https://api.github.com/users/$cleanOwner/repos?sort=updated&per_page=15")
          .header("Accept", "application/vnd.github+json")
          .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
          .build()

        httpClient.newCall(reposReq).execute().use { resp ->
          if (resp.isSuccessful) {
            val bodyStr = resp.body?.string().orEmpty()
            val arr = JSONArray(bodyStr)
            if (arr.length() > 0) {
              var chosenObj: JSONObject = arr.getJSONObject(0)
              for (i in 0 until arr.length()) {
                val candidate = arr.getJSONObject(i)
                val lang = candidate.optString("language", "")
                val name = candidate.optString("name", "").lowercase()
                val desc = candidate.optString("description", "").lowercase()
                if (
                  lang.equals("Kotlin", ignoreCase = true) ||
                  name.contains("leave") ||
                  name.contains("med") ||
                  desc.contains("leave")
                ) {
                  chosenObj = candidate
                  break
                }
              }
              cleanRepo = chosenObj.optString("name", "")
              val defaultBr = chosenObj.optString("default_branch", "")
              if (defaultBr.isNotBlank()) {
                cleanBranch = defaultBr
              }
            }
          }
        }
      }

      if (cleanRepo.isBlank()) {
        val profileReposUrl = "https://github.com/$cleanOwner?tab=repositories"
        return@withContext GitHubUpdateCheckResult(
          isSuccess = false,
          updateAvailable = false,
          hasDirectApkAsset = false,
          resolvedOwner = cleanOwner,
          resolvedRepo = "",
          resolvedBranch = cleanBranch,
          currentInstalledVersion = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
          remoteVersionLabel = "Repo Not Found",
          latestCommitShaShort = "—",
          latestCommitMessage = "Enter your GitHub repository name or open github.com/$cleanOwner",
          publishedAtFormatted = "Just now",
          directApkDownloadUrl = profileReposUrl,
          releasePageUrl = profileReposUrl,
          repoPageUrl = profileReposUrl,
          actionsPageUrl = profileReposUrl,
          statusMessage = "Could not auto-detect public repo for $cleanOwner. Opening GitHub repositories page."
        )
      }

      saveGitHubCoordinates(context, cleanOwner, cleanRepo, cleanBranch)

      val repoPageUrl = "https://github.com/$cleanOwner/$cleanRepo"
      val releasesHomeUrl = "https://github.com/$cleanOwner/$cleanRepo/releases"
      val actionsHomeUrl = "https://github.com/$cleanOwner/$cleanRepo/actions"

      // 2. Scan recent GitHub Releases (up to 10) so we catch both the newest release tag AND any attached .apk asset
      var releaseTag = ""
      var releaseName = ""
      var releaseBody = ""
      var releasePublishedAt = ""
      var releaseAssetApkUrl = ""
      var releaseHtmlUrl = releasesHomeUrl

      val releasesListReq = Request.Builder()
        .url("https://api.github.com/repos/$cleanOwner/$cleanRepo/releases?per_page=10")
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
        .build()

      httpClient.newCall(releasesListReq).execute().use { resp ->
        if (resp.isSuccessful) {
          val releasesArr = JSONArray(resp.body?.string().orEmpty())
          if (releasesArr.length() > 0) {
            val newestRelease = releasesArr.getJSONObject(0)
            releaseTag = newestRelease.optString("tag_name", "")
            releaseName = newestRelease.optString("name", releaseTag)
            releaseBody = newestRelease.optString("body", "").trim()
            releasePublishedAt = newestRelease.optString("published_at", "").take(16).replace("T", " ")
            releaseHtmlUrl = newestRelease.optString("html_url", releasesHomeUrl)

            // Search all recent releases for the newest .apk asset
            for (rIdx in 0 until releasesArr.length()) {
              val relObj = releasesArr.getJSONObject(rIdx)
              val assets = relObj.optJSONArray("assets") ?: continue
              for (aIdx in 0 until assets.length()) {
                val asset = assets.getJSONObject(aIdx)
                val assetName = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                  releaseAssetApkUrl = downloadUrl
                  break
                }
              }
              if (releaseAssetApkUrl.isNotBlank()) break
            }
          }
        }
      }

      // 3. Also check Latest Commit on the target branch
      var commitShaShort = ""
      var commitMessage = ""
      var commitDate = ""

      val commitReq = Request.Builder()
        .url("https://api.github.com/repos/$cleanOwner/$cleanRepo/commits/$cleanBranch")
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", "TN-MedLeave-Pro-Android-Updater")
        .build()

      httpClient.newCall(commitReq).execute().use { resp ->
        if (resp.isSuccessful) {
          val json = JSONObject(resp.body?.string().orEmpty())
          commitShaShort = json.optString("sha", "").take(7)
          val commitObj = json.optJSONObject("commit")
          commitMessage = commitObj?.optString("message", "")?.lines()?.firstOrNull().orEmpty()
          commitDate = commitObj
            ?.optJSONObject("committer")
            ?.optString("date", "")
            ?.take(16)
            ?.replace("T", " ")
            .orEmpty()
        }
      }

      // 4. Resolve a 100% verified, non-404 target URL:
      //    - First priority: An attached .apk asset on GitHub Releases (verified 200 OK).
      //    - Second priority: A raw .apk file in the repo ONLY IF verifyUrlReturns200() confirms it exists (never blindly open a 404 raw URL!).
      //    - Third priority: The verified GitHub Release page (e.g. /releases/tag/v1.0.25 or /releases) or Repository page.
      var verifiedDirectApkUrl = ""
      if (releaseAssetApkUrl.isNotBlank() && verifyUrlReturns200(releaseAssetApkUrl)) {
        verifiedDirectApkUrl = releaseAssetApkUrl
      } else {
        val candidateRawUrls = listOf(
          "https://github.com/$cleanOwner/$cleanRepo/releases/latest/download/TN-MedLeave-Pro.apk",
          "https://github.com/$cleanOwner/$cleanRepo/releases/latest/download/app-debug.apk",
          "https://github.com/$cleanOwner/$cleanRepo/raw/$cleanBranch/TN-MedLeave-Pro.apk",
          "https://github.com/$cleanOwner/$cleanRepo/raw/$cleanBranch/app/build/outputs/apk/debug/app-debug.apk"
        )
        for (candidate in candidateRawUrls) {
          if (verifyUrlReturns200(candidate)) {
            verifiedDirectApkUrl = candidate
            break
          }
        }
      }

      val hasDirectApk = verifiedDirectApkUrl.isNotBlank()
      val verifiedWebPageUrl = when {
        releaseHtmlUrl.isNotBlank() && verifyUrlReturns200(releaseHtmlUrl) -> releaseHtmlUrl
        verifyUrlReturns200(releasesHomeUrl) -> releasesHomeUrl
        else -> repoPageUrl
      }

      val bestTargetUrl = if (hasDirectApk) verifiedDirectApkUrl else verifiedWebPageUrl

      val remoteId = releaseTag.ifBlank { commitShaShort }
      val previousSyncedId = getLastSyncedSha(context)
      val isNewUpdateAvailable = remoteId.isNotBlank() && remoteId != previousSyncedId

      val remoteVersionDisplay = when {
        releaseTag.isNotBlank() && commitShaShort.isNotBlank() -> "$releaseTag ($commitShaShort)"
        releaseTag.isNotBlank() -> releaseTag
        commitShaShort.isNotBlank() -> "Commit #$commitShaShort"
        else -> "Latest $cleanBranch"
      }

      val summaryLine = when {
        hasDirectApk && isNewUpdateAvailable ->
          "APK Update Ready on $cleanOwner/$cleanRepo: $remoteVersionDisplay • Tap 'Update APK Now' to download"
        hasDirectApk ->
          "Verified APK on $cleanOwner/$cleanRepo ($remoteVersionDisplay) • Ready for 1-tap APK download"
        releaseTag.isNotBlank() ->
          "Connected to $cleanOwner/$cleanRepo ($remoteVersionDisplay) • Release page verified (push latest build or run workflow to attach APK binary)"
        else ->
          "Connected to $cleanOwner/$cleanRepo ($remoteVersionDisplay) • Linked to live GitHub repository"
      }

      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_LAST_CHECK_SUMMARY, summaryLine)
        .putString(KEY_LAST_DIRECT_APK_URL, bestTargetUrl)
        .apply()

      GitHubUpdateCheckResult(
        isSuccess = true,
        updateAvailable = isNewUpdateAvailable,
        hasDirectApkAsset = hasDirectApk,
        resolvedOwner = cleanOwner,
        resolvedRepo = cleanRepo,
        resolvedBranch = cleanBranch,
        currentInstalledVersion = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
        remoteVersionLabel = remoteVersionDisplay,
        latestCommitShaShort = commitShaShort.ifBlank { "latest" },
        latestCommitMessage = commitMessage.ifBlank { releaseName.ifBlank { "Latest AI Studio GitHub Push" } },
        publishedAtFormatted = releasePublishedAt.ifBlank { commitDate.ifBlank { "Live on GitHub" } },
        directApkDownloadUrl = bestTargetUrl,
        releasePageUrl = verifiedWebPageUrl,
        repoPageUrl = repoPageUrl,
        actionsPageUrl = actionsHomeUrl,
        releaseBody = releaseBody,
        statusMessage = summaryLine
      )
    } catch (e: Exception) {
      val fallbackWebUrl = if (cleanRepo.isNotBlank()) {
        "https://github.com/$cleanOwner/$cleanRepo"
      } else {
        "https://github.com/$cleanOwner?tab=repositories"
      }
      GitHubUpdateCheckResult(
        isSuccess = false,
        updateAvailable = false,
        hasDirectApkAsset = false,
        resolvedOwner = cleanOwner,
        resolvedRepo = cleanRepo,
        resolvedBranch = cleanBranch,
        currentInstalledVersion = "v${BuildConfig.VERSION_NAME} (#${BuildConfig.VERSION_CODE})",
        remoteVersionLabel = "Offline / Check Repo",
        latestCommitShaShort = "—",
        latestCommitMessage = e.localizedMessage ?: "Network error while contacting api.github.com",
        publishedAtFormatted = "—",
        directApkDownloadUrl = fallbackWebUrl,
        releasePageUrl = fallbackWebUrl,
        repoPageUrl = fallbackWebUrl,
        actionsPageUrl = if (cleanRepo.isNotBlank()) "https://github.com/$cleanOwner/$cleanRepo/actions" else fallbackWebUrl,
        statusMessage = "Could not query GitHub API (${e.javaClass.simpleName}). Opening GitHub page directly."
      )
    }
  }

  /**
   * If [apkOrReleaseUrl] points to a verified .apk binary, enqueues it in Android's system
   * DownloadManager AND opens the link so the user gets an immediate download notification;
   * if it points to a verified GitHub Release/Repo/Actions web page, opens it cleanly in the browser without 404.
   */
  fun markUpdateDownloadedAndOpenUrl(
    context: Context,
    apkOrReleaseUrl: String,
    syncedVersionId: String = "",
    versionLabel: String = ""
  ): Boolean {
    if (syncedVersionId.isNotBlank()) {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_LAST_SYNCED_SHA, syncedVersionId)
        .apply()
    }

    val cleanUrl = apkOrReleaseUrl.trim()
    val isApkBinary = cleanUrl.endsWith(".apk", ignoreCase = true)

    if (isApkBinary) {
      runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm != null) {
          val fileSafeTag = versionLabel.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
          val request = DownloadManager.Request(Uri.parse(cleanUrl))
            .setTitle("TN MedLeave Pro Update ($versionLabel)")
            .setDescription("Downloading latest Android APK from GitHub Releases...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setMimeType("application/vnd.android.package-archive")
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)
            .setDestinationInExternalPublicDir(
              Environment.DIRECTORY_DOWNLOADS,
              "TN-MedLeave-Pro-$fileSafeTag.apk"
            )
          dm.enqueue(request)
        }
      }
    }

    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
      context.startActivity(intent)
    }
    return isApkBinary
  }

  /**
   * Throttled silent once-per-day background check against GitHub Releases.
   * Returns a [GitHubUpdateCheckResult] only when an actual newer release or APK is found
   * and has not already been synced or dismissed by the user.
   */
  suspend fun checkForUpdateSilently(
    context: Context,
    forceCheck: Boolean = false
  ): GitHubUpdateCheckResult? {
    if (!isAutoCheckOnLaunchEnabled(context) && !forceCheck) return null
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    val lastCheckMs = prefs.getLong(KEY_LAST_SILENT_CHECK_EPOCH_MS, 0L)
    if (!forceCheck && lastCheckMs > 0L && (now - lastCheckMs) < SILENT_CHECK_INTERVAL_MS) {
      return null
    }

    val result = checkForUpdatesFromGitHub(
      context = context,
      ownerInput = getOwner(context),
      repoInput = getRepo(context),
      branchInput = getBranch(context)
    )
    prefs.edit().putLong(KEY_LAST_SILENT_CHECK_EPOCH_MS, now).apply()

    if (!result.isSuccess) return null
    val remoteKey = result.remoteVersionLabel.trim()
    val dismissedKey = prefs.getString(KEY_DISMISSED_REMOTE_ID, "").orEmpty()
    val installedClean = BuildConfig.VERSION_NAME.trim().removePrefix("v")
    val remoteTagClean = remoteKey.substringBefore(" ").trim().removePrefix("v")

    val matchesInstalledTag = installedClean.isNotBlank() &&
      remoteTagClean.isNotBlank() &&
      remoteTagClean.equals(installedClean, ignoreCase = true)

    val isActionableNewUpdate = result.updateAvailable &&
      !matchesInstalledTag &&
      remoteKey.isNotBlank() &&
      remoteKey != dismissedKey

    return if (isActionableNewUpdate) result else null
  }

  fun dismissSilentUpdateNotice(context: Context, remoteVersionLabel: String) {
    if (remoteVersionLabel.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_DISMISSED_REMOTE_ID, remoteVersionLabel.trim())
      .apply()
  }
}
