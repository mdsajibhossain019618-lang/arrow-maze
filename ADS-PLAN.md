# Arrow Maze — Ads Plan

## মূল নিয়ম
- Ad কখনো game-এর button, arrow, board বা লেখা ঢাকবে না।
- Game-ও কখনো ad ঢাকবে না।
- প্রতিটা ad-এর জন্য আগেই জায়গা রাখা থাকবে। Ad load না হলে ফাঁকা বাক্স game ঢেকে রাখবে না।
- Test ad দিয়ে আগে ফোনে পরীক্ষা হবে। আপনি বললে তবেই real ad চালু হবে।
- ভুল করে click হওয়ার মতো জায়গায় ad বসানো যাবে না।

## ১. Banner Ad
- **কোথায়:** প্রতিটা page-এর একদম নিচে — Home, Levels, Game page-এ।
- **জায়গা:** নিচে আলাদা করে রাখা নির্দিষ্ট জায়গায় (reserved space)। উপরের button/board থেকে ফাঁক থাকবে, যাতে ভুল click না হয়।
- **কখন:** Page খুললেই আসবে, খেলার সময় থাকবে।
- **কখন থাকবে না:** Full-screen ad (interstitial/rewarded) চলার সময় banner দেখা যাবে না।
- **Ad না এলে:** জায়গাটা ফাঁকা/স্বচ্ছ থাকবে, game-এর কিছু ঢাকবে না।

## ২. Interstitial Ad (Full-screen)
- **কোথায়:** শুধু level শেষ হওয়ার পর, পরের level শুরু হওয়ার আগে — খেলার মাঝখানে কখনো না।
- **কখন আসবে:**
  - প্রতি ৩টা level শেষ হলে ১ বার।
  - প্রথম ৫টা level-এ কোনো interstitial আসবে না (নতুন player আগে খেলা শিখুক)।
  - দুইটা interstitial-এর মাঝে কমপক্ষে ৬০ সেকেন্ড ফাঁক থাকবে।
- **কখন আসবে না:**
  - Level fail / heart শেষ হওয়ার সঙ্গে সঙ্গে না।
  - App খোলার সঙ্গে সঙ্গে না।
  - Rewarded ad দেখার ঠিক পরেই না।
- **বন্ধ করা:** Ad শেষ হলে close button দিয়ে বন্ধ করে পরের level-এ যাওয়া যাবে।

## ৩. Rewarded Ad (নিজে বেছে দেখা)
- **কোথায় / কখন:** শুধু player নিজে button চাপলে। জোর করে কখনো দেখানো হবে না।
- **কী পাওয়া যাবে:**
  - Hint শেষ হলে: ad দেখে ১টা free hint।
  - Heart শেষ হলে: ad দেখে আবার ৩টা heart নিয়ে একই level চালিয়ে যাওয়া।
  - Daily Gift-এ: ad দেখে double coin।
- **নিয়ম:** পুরো ad দেখলেই reward মিলবে। মাঝখানে বন্ধ করলে reward মিলবে না, এটা button-এর পাশে পরিষ্কার লেখা থাকবে।
- **সীমা:** একই reward বারবার নেওয়ার ক্ষেত্রে দিনে সীমা থাকবে, যাতে ad-এর অপব্যবহার না হয়।

## Test Ad বনাম Real Ad
| | Test Ad | Real Ad |
|---|---|---|
| কখন | এখন, ফোনে পরীক্ষার সময় | আপনি ready বললে |
| আয় | কোনো আয় হবে না | আসল আয় হবে |
| চেনা যাবে | "TEST AD" লেখা থাকবে | আসল বিজ্ঞাপন দেখাবে |

- Real ad চালুর আগে AdMob-এ Arrow Maze-এর আলাদা app আর ৩টা ad unit (Banner, Interstitial, Rewarded) বানাতে হবে।
- নিজের ফোনে real ad-এ কখনো নিজে click করা যাবে না — এতে AdMob account বন্ধ হতে পারে।

## Policy-র নিরাপত্তা
- খেলার মাঝখানে হঠাৎ full-screen ad আসবে না।
- Ad-এর উপর বা পাশে ভুল click হওয়ার মতো button রাখা যাবে না।
- "Ad দেখলেই coin/টাকা" ধরনের জোর করা বা লোভ দেখানো লেখা থাকবে না; rewarded ad শুধু hint/heart/double gift-এর জন্য।
- বাচ্চাদের জন্য আলাদা নিয়ম মানা হবে না, কারণ এটা বাচ্চাদের game নয়; তবু ad-এর content family-safe রাখা হবে।
- Ad load fail হলে game আটকে থাকবে না — player সরাসরি খেলা চালিয়ে যেতে পারবে।

## সংক্ষেপে
- Banner: নিচে সবসময়, আলাদা জায়গায়।
- Interstitial: প্রতি ৩ level পর ১ বার, প্রথম ৫ level-এ নয়, কমপক্ষে ৬০ সেকেন্ড ফাঁক।
- Rewarded: শুধু player চাইলে — hint, heart, double gift।
- আগে test ad, আপনার কথায় real ad।
