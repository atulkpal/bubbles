"""Writes res/values/strings.xml (English) and res/values-hi/strings.xml (Hindi) from one table.

  python -I tools/strings/make_strings.py app/src/main/res
"""

import sys
from xml.sax.saxutils import escape

RES = sys.argv[1]

S = {
 "app_name": ("Hushpop", None),
 # pause / results
 "paused": ("Paused", "रुका हुआ"),
 "pause_take_a_breath": ("Take a breath.", "एक गहरी साँस लें।"),
 "resume": ("Resume", "फिर शुरू करें"),
 "restart_level": ("Restart level", "लेवल फिर से शुरू करें"),
 "home": ("Home", "होम"),
 "level_n": ("Level %1$d", "लेवल %1$d"),
 "level_clear": ("Clear!", "पूरा हुआ!"),
 "cd_star_earned": ("Star earned", "स्टार मिला"),
 "cd_star_not_earned": ("Star not earned", "स्टार नहीं मिला"),
 "best_n": ("Best %1$d", "सबसे अच्छा %1$d"),
 "plus_coins": ("+%1$d coins", "+%1$d सिक्के"),
 "level_unlocked": ("Level %1$d unlocked", "लेवल %1$d खुल गया"),
 "next_level_n": ("Next: level %1$d", "अगला: लेवल %1$d"),
 "coins_watch_video": ("+%1$d coins · watch a short video", "+%1$d सिक्के · छोटा वीडियो देखें"),
 "all_levels_cleared": ("All levels cleared", "सारे लेवल पूरे"),
 "all_levels_cleared_sub": ("You cleared all %1$d levels. Lovely.", "आपने सारे %1$d लेवल पूरे कर लिए। बहुत बढ़िया।"),
 "times_up": ("Time's up", "समय पूरा"),
 "times_up_hint": ("Every pop adds a little time.", "हर पॉप से थोड़ा समय जुड़ता है।"),
 "new_best": ("New best!", "नया रिकॉर्ड!"),
 "coins_n": ("Coins %1$d", "सिक्के %1$d"),
 "try_again": ("Try again", "फिर कोशिश करें"),
 "continue_watch_video": ("Continue · watch a short video", "जारी रखें · छोटा वीडियो देखें"),
 "continue_coins": ("Continue · %1$d coins", "जारी रखें · %1$d सिक्के"),
 # consent
 "consent_title": ("Ads help keep Hushpop free", "विज्ञापनों से Hushpop मुफ़्त रहता है"),
 "consent_body": ("Can our ad partners use your device's ad ID to show ads that fit you? You'll see ads either way. You can change this any time in Settings.",
                  "क्या हमारे विज्ञापन पार्टनर आपके डिवाइस की विज्ञापन ID से आपकी पसंद के विज्ञापन दिखा सकते हैं? विज्ञापन दोनों हालात में दिखेंगे। आप इसे कभी भी सेटिंग्स में बदल सकते हैं।"),
 "consent_allow": ("Allow", "अनुमति दें"),
 "consent_deny": ("Don't allow", "अनुमति न दें"),
 # settings
 "settings_title": ("Settings", "सेटिंग्स"),
 "close_settings": ("Close settings", "सेटिंग्स बंद करें"),
 "coins_pill": ("%1$d coins", "%1$d सिक्के"),
 "audio_haptics": ("Audio and haptics", "आवाज़ और वाइब्रेशन"),
 "sound": ("Sound", "आवाज़"),
 "music": ("Music", "संगीत"),
 "effects_volume": ("Effects volume", "इफ़ेक्ट की आवाज़"),
 "music_volume": ("Music volume", "संगीत की आवाज़"),
 "float_music": ("Float music", "फ़्लोट का संगीत"),
 "float_music_help": ("Bubbles arrive on the beat. Breathe always plays Calm.", "बुलबुले बीट पर आते हैं। ब्रीद में हमेशा शांत संगीत बजता है।"),
 "track_lofi": ("Lo-fi", "लो-फ़ाई"),
 "track_house": ("House", "हाउस"),
 "track_calm": ("Calm", "शांत"),
 "cd_track_selected": ("%1$s, selected", "%1$s, चुना हुआ"),
 "music_credits": ("Music credits", "संगीत का श्रेय"),
 "music_credits_ours": ("Lo-fi, House and Calm are made by Ashwath AI. Other songs, licensed CC BY 3.0:",
                        "लो-फ़ाई, हाउस और शांत Ashwath AI ने बनाए हैं। बाकी गाने CC BY 3.0 लाइसेंस के तहत:"),
 "music_credit_line": ("%1$s by %2$s", "%2$s का %1$s"),
 "license": ("Licence", "लाइसेंस"),
 "haptics": ("Haptics", "वाइब्रेशन"),
 "reduced_motion": ("Reduced motion", "कम हलचल"),
 "premium": ("Premium", "प्रीमियम"),
 "supporter_pack": ("Supporter Pack", "सपोर्टर पैक"),
 "supporter_pack_body": ("Removes every ad for good, unlocks the Moonlit Pearl soap, and bonus videos pay out instantly. Thank you for supporting a one-person studio.",
                         "सारे विज्ञापन हमेशा के लिए हटाता है, Moonlit Pearl साबुन खोलता है, और बोनस वीडियो का इनाम तुरंत मिलता है। एक व्यक्ति के स्टूडियो का साथ देने के लिए धन्यवाद।"),
 "become_supporter": ("Become a supporter", "सपोर्टर बनें"),
 "supporter_thanks": ("Supporter · no ads · thank you", "सपोर्टर · कोई विज्ञापन नहीं · धन्यवाद"),
 "privacy": ("Privacy", "प्राइवेसी"),
 "personalised_ads": ("Personalised ads", "पसंद के हिसाब से विज्ञापन"),
 "personalised_ads_help": ("When on, our ad partners may use your device's ad ID to show ads that fit you. When off, you still see ads, just not personalised ones.",
                           "चालू होने पर हमारे विज्ञापन पार्टनर आपके डिवाइस की विज्ञापन ID से आपकी पसंद के विज्ञापन दिखा सकते हैं। बंद होने पर भी विज्ञापन दिखेंगे, बस आपकी पसंद के हिसाब से नहीं।"),
 "achievements": ("Achievements", "उपलब्धियाँ"),
 "achievements_count": ("%1$d of %2$d unlocked", "%2$d में से %1$d मिलीं"),
 "stats": ("Stats", "आँकड़े"),
 "stat_lifetime_pops": ("Lifetime pops", "कुल पॉप"),
 "stat_best_combo": ("Best combo", "सबसे बड़ा कॉम्बो"),
 "stat_games_played": ("Games played", "खेले गए गेम"),
 "stat_days": ("Days with Hushpop", "Hushpop के साथ दिन"),
 "stat_soaps": ("Soaps collected", "जमा किए साबुन"),
 "about": ("About", "जानकारी"),
 "about_tagline": ("A calm bubble toy. Pop, breathe, repeat.", "एक शांत बुलबुला खिलौना। फोड़ें, साँस लें, दोहराएँ।"),
 "copyright": ("© 2026 Ashwath AI. All rights reserved.", "© 2026 Ashwath AI. सर्वाधिकार सुरक्षित।"),
 "link_delete_data": ("Delete data", "डेटा हटाएँ"),
 "cd_unlocked": ("Unlocked", "खुला"),
 "cd_locked": ("Locked", "बंद"),
 "keep_playing_reveal": ("Keep playing to reveal", "जानने के लिए खेलते रहें"),
 "achievement_unlocked": ("Achievement unlocked", "उपलब्धि मिली"),
 # achievements
 "ach_pops_100": ("First Hundred", "पहले सौ"), "ach_pops_100_d": ("Pop 100 bubbles", "100 बुलबुले फोड़ें"),
 "ach_pops_1000": ("Pop Enthusiast", "पॉप के शौकीन"), "ach_pops_1000_d": ("Pop 1,000 bubbles", "1,000 बुलबुले फोड़ें"),
 "ach_pops_10000": ("Bubble Legend", "बुलबुला लीजेंड"), "ach_pops_10000_d": ("Pop 10,000 bubbles", "10,000 बुलबुले फोड़ें"),
 "ach_combo_10": ("Chain Starter", "चेन की शुरुआत"), "ach_combo_10_d": ("Reach a 10x combo", "10x कॉम्बो बनाएँ"),
 "ach_combo_25": ("Combo Artist", "कॉम्बो कलाकार"), "ach_combo_25_d": ("Reach a 25x combo", "25x कॉम्बो बनाएँ"),
 "ach_combo_50": ("Combo Master", "कॉम्बो मास्टर"), "ach_combo_50_d": ("Reach a 50x combo", "50x कॉम्बो बनाएँ"),
 "ach_level_5": ("Getting Somewhere", "आगे बढ़ रहे हैं"), "ach_level_5_d": ("Clear level 5", "लेवल 5 पूरा करें"),
 "ach_level_20": ("Deep Diver", "गहरे गोताखोर"), "ach_level_20_d": ("Clear level 20", "लेवल 20 पूरा करें"),
 "ach_soap_1": ("First Soap", "पहला साबुन"), "ach_soap_1_d": ("Fill the jar and unlock a new soap", "जार भरें और नया साबुन खोलें"),
 "ach_soaps_all": ("Soap Collector", "साबुन संग्रहकर्ता"), "ach_soaps_all_d": ("Collect every soap on the shelf", "शेल्फ़ के सारे साबुन जमा करें"),
 "ach_games_10": ("Regular", "रोज़ के खिलाड़ी"), "ach_games_10_d": ("Play 10 games", "10 गेम खेलें"),
 "ach_days_7": ("A Calm Week", "एक शांत हफ़्ता"), "ach_days_7_d": ("Pop on 7 different days", "7 अलग-अलग दिन पॉप करें"),
 # float HUD + breathe
 "open_soap_shelf": ("Open soap shelf", "साबुन शेल्फ़ खोलें"),
 "open_menu": ("Open menu", "मेन्यू खोलें"),
 "menu": ("Menu", "मेन्यू"),
 "breathe_for": ("Breathe for", "कितनी देर साँस लें"),
 "breathe": ("Breathe", "साँस लें"),
 "cancel": ("Cancel", "रद्द करें"),
 "blow_hint": ("Hold anywhere to blow your own bubble", "कहीं भी दबाकर रखें और अपना बुलबुला फुलाएँ"),
 "breathe_end": ("End", "बस करें"),
 "breath_in": ("Breathe in…", "साँस अंदर…"),
 "breath_hold": ("Hold…", "रोकें…"),
 "breath_out": ("Breathe out…", "साँस बाहर…"),
 "breath_pop": ("Pop it gently", "धीरे से फोड़ें"),
 # challenge HUD
 "score": ("Score", "स्कोर"),
 "best": ("Best", "बेस्ट"),
 "level": ("Level", "लेवल"),
 "seconds_short": ("%1$ds", "%1$d से."),
 "bubbles_left": ("Bubbles left: %1$d", "बचे बुलबुले: %1$d"),
 "pause": ("Pause", "रोकें"),
 "combo_x": ("Combo x%1$d", "कॉम्बो x%1$d"),
 "pu_slow": ("Slow", "धीमा"), "pu_freeze": ("Freeze", "जमाओ"), "pu_multi": ("Multi", "मल्टी"), "pu_prism": ("Prism", "प्रिज़्म"),
 # pop words
 "pop_crack": ("Crack!", "चटक!"),
 "pop_boss": ("Boss %1$d", "बॉस %1$d"),
 "pop_boss_down": ("Boss down! +%1$d", "बॉस गिरा! +%1$d"),
 "pop_chain": ("Chain x%1$d! +%2$d", "चेन x%1$d! +%2$d"),
 "pop_combo": ("Combo x%1$d!", "कॉम्बो x%1$d!"),
 "pop_new_type": ("New: %1$s", "नया: %1$s"),
 "type_bomb": ("Bomb", "बम"), "type_frozen": ("Frozen", "बर्फ़ीला"), "type_rainbow": ("Rainbow", "इंद्रधनुष"), "type_boss": ("Boss", "बॉस"),
 # ad toasts
 "ad_limit_today": ("That's all the bonus videos for today. Come back tomorrow!", "आज के बोनस वीडियो खत्म। कल फिर आइए!"),
 "ad_try_again_in": ("Try again in %1$d seconds.", "%1$d सेकंड बाद फिर कोशिश करें।"),
 "ad_unavailable": ("No video available right now. Please try again in a moment.", "अभी कोई वीडियो नहीं है। थोड़ी देर में फिर कोशिश करें।"),
 # menu
 "menu_tagline": ("pop · breathe · repeat", "फोड़ें · साँस लें · दोहराएँ"),
 "mode_float": ("Float", "फ़्लोट"),
 "challenge_all_cleared": ("Challenge · all %1$d cleared", "चैलेंज · सारे %1$d पूरे"),
 "challenge_level": ("Challenge · level %1$d", "चैलेंज · लेवल %1$d"),
 "hide_levels": ("Hide levels", "लेवल छिपाएँ"),
 "choose_level": ("Choose a level", "लेवल चुनें"),
 "play_level": ("Play level %1$d", "लेवल %1$d खेलें"),
 "menu_footer": ("Float is endless and calm. Challenge has 20 timed levels when you want a goal.",
                 "फ़्लोट अंतहीन और शांत है। जब कोई लक्ष्य चाहिए, तो चैलेंज में समय वाले 20 लेवल हैं।"),
 # shelf
 "soap_shelf": ("Soap Shelf", "साबुन शेल्फ़"),
 "close_soap_shelf": ("Close soap shelf", "साबुन शेल्फ़ बंद करें"),
 "shelf_all_collected": ("Every soap collected. Thank you for popping!", "सारे साबुन जमा हो गए। पॉप करने के लिए धन्यवाद!"),
 "shelf_drops": ("%1$d / %2$d drops", "%1$d / %2$d बूँदें"),
 "shelf_each_pop": ("Each pop adds a drop. Fill the jar to unlock %1$s.", "हर पॉप से एक बूँद जुड़ती है। %1$s खोलने के लिए जार भरें।"),
 "shelf_drops_bonus": ("+%1$d drops", "+%1$d बूँदें"),
 "shelf_drops_bonus_video": ("+%1$d drops · watch a short video", "+%1$d बूँदें · छोटा वीडियो देखें"),
 "shelf_add_drops": ("Add %1$d drops", "%1$d बूँदें जोड़ें"),
 "use_todays_soap": ("Use today's soap", "आज का साबुन इस्तेमाल करें"),
 "soap_of_the_day": ("Soap of the day", "आज का साबुन"),
 "yours_to_keep": ("Yours to keep", "अब यह आपका है"),
 "free_today": ("Free for everyone today", "आज सबके लिए मुफ़्त"),
 "in_use": ("In use", "इस्तेमाल में"),
 "use_soap": ("Use %1$s", "%1$s इस्तेमाल करें"),
 "soap_locked_cd": ("%1$s, locked", "%1$s, बंद"),
 "supporter_soap": ("Supporter soap · thank you", "सपोर्टर साबुन · धन्यवाद"),
 "comes_with_supporter": ("Comes with the Supporter Pack (Settings)", "सपोर्टर पैक के साथ मिलता है (सेटिंग्स)"),
 "never_resets": ("Missed a day? No worries, it never resets.", "कोई दिन छूट गया? कोई बात नहीं, यह गिनती कभी शून्य नहीं होती।"),
 "new_soap": ("New soap · %1$s", "नया साबुन · %1$s"),
}

P = {
 "videos_left_today": (("%d video left today", "%d videos left today"), ("आज %d वीडियो बाकी", "आज %d वीडियो बाकी")),
 "pops_today": (("%d pop today", "%d pops today"), ("आज %d पॉप", "आज %d पॉप")),
 "minutes_short": (("%d min", "%d min"), ("%d मिनट", "%d मिनट")),
 "days_with_hushpop": (("%d day with Hushpop", "%d days with Hushpop"), ("Hushpop के साथ %d दिन", "Hushpop के साथ %d दिन")),
 "calm_breaths": (("Nice. %d calm breath.", "Nice. %d calm breaths."), ("बढ़िया। %d शांत साँस।", "बढ़िया। %d शांत साँसें।")),
}

A = {
 "praise": (["Pop!", "Splendid!", "Awesome!", "Boom!", "Nice!", "Bubble!", "Magic!", "Splosh!", "Glorious!", "Luminous!", "Serene!", "Beautiful!"],
            ["पॉप!", "शानदार!", "वाह!", "बूम!", "बढ़िया!", "बुलबुला!", "जादू!", "छपाक!", "कमाल!", "चमकदार!", "सुकून!", "सुंदर!"]),
}


def esc(s):
    s = escape(s).replace("'", "\\'").replace('"', '\\"')
    return s


def write(path, idx):
    out = ["<?xml version=\"1.0\" encoding=\"utf-8\"?>", "<!-- Generated from one table (en + hi); edit both languages together. -->", "<resources>"]
    for k, v in S.items():
        text = v[idx]
        if text is None:
            continue
        fmt = ' formatted="false"' if "%" in text and "$" not in text else ""
        out.append(f'    <string name="{k}"{fmt}>{esc(text)}</string>')
    for k, (en, hi) in P.items():
        one, other = (en, hi)[idx]
        out.append(f'    <plurals name="{k}">')
        out.append(f'        <item quantity="one">{esc(one)}</item>')
        out.append(f'        <item quantity="other">{esc(other)}</item>')
        out.append("    </plurals>")
    for k, (en, hi) in A.items():
        out.append(f'    <string-array name="{k}">')
        for item in (en, hi)[idx]:
            out.append(f"        <item>{esc(item)}</item>")
        out.append("    </string-array>")
    out.append("</resources>\n")
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(out))


import os
write(os.path.join(RES, "values", "strings.xml"), 0)
os.makedirs(os.path.join(RES, "values-hi"), exist_ok=True)
write(os.path.join(RES, "values-hi", "strings.xml"), 1)
missing = [k for k, v in S.items() if v[1] is None and k != "app_name"]
print("strings", len(S), "plurals", len(P), "arrays", len(A), "missing hi:", missing)
