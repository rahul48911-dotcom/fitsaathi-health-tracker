// FitSaathi Nutrition Database, Hinglish Voice Parser & Health Calculator
// Pre-configured for Eggetarian (Veg + Eggs, occasional Non-Veg) Indian diet.

window.FitSaathiDB = (function () {
  const DEFAULT_PROFILE = {
    name: 'Aap',
    age: 42,
    sex: 'male', // editable in Profile
    heightFt: 5,
    heightIn: 10.5,
    heightCm: 179.07, // 70.5 in * 2.54
    currentWeight: 92.0,
    targetWeight: 85.0,
    dietType: 'eggetarian', // 'veg', 'eggetarian', 'nonveg'
    activityLevel: 'light', // 'sedentary' (1.2), 'light' (1.375), 'moderate' (1.55), 'active' (1.725)
    weeklyLossKg: 0.5, // 0, 0.25, 0.5, 0.75
    proteinPerKgTarget: 1.6, // 1.2, 1.4, 1.6, 1.8, 2.0
    stepGoal: 8000,
    waterGoalMl: 3200,
    includeWatchCalories: false,
    geminiApiKey: ''
  };

  const ACTIVITY_MULTIPLIERS = {
    sedentary: { factor: 1.2, label: 'Desk Job (Kam movement, <4k steps)' },
    light: { factor: 1.375, label: 'Light Active (5k-8k steps, 1-3 workouts)' },
    moderate: { factor: 1.55, label: 'Moderate Active (8k-11k steps, 3-5 workouts)' },
    active: { factor: 1.725, label: 'Very Active (Heavy workout / daily sports)' }
  };

  // Diet tags: 'veg' | 'egg' | 'nonveg' (occasional)
  const FOODS = [
    // Eggs & High Protein
    { id: 'boiled_egg', name: 'Boiled Egg (Ubla Anda)', unit: 'egg', cal: 78, p: 6.3, c: 0.6, f: 5.3, diet: 'egg', cat: 'Eggs & Protein', aliases: ['boiled egg', 'egg', 'eggs', 'anda', 'ande', 'ubla anda', 'अंडा', 'अंडे', 'उबला अंडा'] },
    { id: 'egg_white', name: 'Egg White (Safed Anda)', unit: 'egg white', cal: 17, p: 3.6, c: 0.2, f: 0.1, diet: 'egg', cat: 'Eggs & Protein', aliases: ['egg white', 'egg whites', 'safed anda', 'white egg'] },
    { id: 'omelette_2', name: 'Masala Omelette (2 Eggs)', unit: 'plate', cal: 210, p: 13.0, c: 3.0, f: 16.0, diet: 'egg', cat: 'Eggs & Protein', aliases: ['omelette', 'omlet', 'egg omelette', 'masala omelette', 'आमलेट', 'ऑमलेट'] },
    { id: 'egg_bhurji', name: 'Egg Bhurji (2 Eggs)', unit: 'katori', cal: 225, p: 13.5, c: 5.0, f: 16.5, diet: 'egg', cat: 'Eggs & Protein', aliases: ['egg bhurji', 'anda bhurji', 'bhurji', 'अंडा भुर्जी'] },
    { id: 'egg_curry', name: 'Egg Curry (2 Eggs)', unit: 'katori', cal: 270, p: 15.0, c: 9.0, f: 19.0, diet: 'egg', cat: 'Eggs & Protein', aliases: ['egg curry', 'anda curry', 'अंडा करी'] },
    { id: 'paneer_raw', name: 'Paneer (100g)', unit: '100g', baseGrams: 100, cal: 265, p: 18.3, c: 3.4, f: 20.8, diet: 'veg', cat: 'Eggs & Protein', aliases: ['paneer', 'raw paneer', 'पनीर'] },
    { id: 'lowfat_paneer', name: 'Low-Fat Paneer (100g)', unit: '100g', baseGrams: 100, cal: 180, p: 20.0, c: 3.5, f: 9.0, diet: 'veg', cat: 'Eggs & Protein', aliases: ['low fat paneer', 'diet paneer'] },
    { id: 'paneer_bhurji', name: 'Paneer Bhurji', unit: 'katori', cal: 240, p: 15.0, c: 6.0, f: 17.0, diet: 'veg', cat: 'Eggs & Protein', aliases: ['paneer bhurji', 'पनीर भुर्जी'] },
    { id: 'paneer_tikka', name: 'Paneer Tikka (6 pcs)', unit: 'plate', cal: 290, p: 21.0, c: 8.0, f: 19.0, diet: 'veg', cat: 'Eggs & Protein', aliases: ['paneer tikka', 'tikka paneer'] },
    { id: 'soya_chunks', name: 'Soya Chunks (50g dry / 1 bowl)', unit: 'bowl', baseGrams: 50, cal: 172, p: 26.0, c: 16.0, f: 0.5, diet: 'veg', cat: 'Eggs & Protein', aliases: ['soya', 'soya chunks', 'nutrela', 'soybean', 'सोया', 'सोया चंक्स'] },
    { id: 'tofu', name: 'Tofu (100g)', unit: '100g', baseGrams: 100, cal: 144, p: 15.5, c: 3.5, f: 8.7, diet: 'veg', cat: 'Eggs & Protein', aliases: ['tofu', 'टोफू'] },
    { id: 'whey_protein', name: 'Whey Protein (1 scoop)', unit: 'scoop', cal: 120, p: 24.0, c: 3.0, f: 1.5, diet: 'veg', cat: 'Eggs & Protein', aliases: ['whey', 'whey protein', 'protein shake', 'shake', 'प्रोटीन शेक'] },
    { id: 'greek_yogurt', name: 'Greek Yogurt / Hung Curd (100g)', unit: '100g', baseGrams: 100, cal: 95, p: 10.0, c: 4.0, f: 4.0, diet: 'veg', cat: 'Eggs & Protein', aliases: ['greek yogurt', 'hung curd', 'yogurt'] },

    // Dal, Legumes & Sabzi
    { id: 'dal_tadka', name: 'Dal Tadka', unit: 'katori', cal: 180, p: 9.0, c: 22.0, f: 6.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['dal', 'daal', 'dal tadka', 'yellow dal', 'arhar dal', 'toor dal', 'दाल', 'दाल तड़का'] },
    { id: 'moong_dal', name: 'Moong Dal (Light)', unit: 'katori', cal: 150, p: 10.0, c: 21.0, f: 3.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['moong dal', 'mung dal', 'मूंग दाल'] },
    { id: 'rajma', name: 'Rajma Curry', unit: 'katori', cal: 210, p: 11.0, c: 32.0, f: 4.5, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['rajma', 'kidney beans', 'राजमा'] },
    { id: 'chole', name: 'Chole / Chana Masala', unit: 'katori', cal: 240, p: 11.0, c: 34.0, f: 7.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['chole', 'chana masala', 'chhole', 'छोले'] },
    { id: 'sprouts', name: 'Sprouts / Kala Chana Chaat', unit: 'bowl', cal: 165, p: 10.0, c: 24.0, f: 3.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['sprouts', 'kala chana', 'chana chaat', 'ankurit', 'स्प्राउट्स', 'चना चाट'] },
    { id: 'palak_paneer', name: 'Palak Paneer', unit: 'katori', cal: 255, p: 13.0, c: 9.0, f: 18.5, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['palak paneer', 'saag paneer', 'पालक पनीर'] },
    { id: 'mixed_veg', name: 'Mixed Veg Sabzi', unit: 'katori', cal: 110, p: 3.0, c: 12.0, f: 5.5, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['sabzi', 'sabji', 'mix veg', 'mixed veg', 'सब्जी', 'मिक्स वेज'] },
    { id: 'bhindi_lauki', name: 'Bhindi / Lauki Sabzi', unit: 'katori', cal: 95, p: 2.5, c: 10.0, f: 5.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['bhindi', 'lauki', 'tori', 'tinda', 'gobi', 'भिंडी', 'लौकी'] },
    { id: 'dal_makhani', name: 'Dal Makhani', unit: 'katori', cal: 280, p: 10.0, c: 28.0, f: 14.0, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['dal makhani', 'makhani dal', 'दाल मखनी'] },
    { id: 'sambhar', name: 'Sambhar', unit: 'katori', cal: 115, p: 5.0, c: 18.0, f: 2.5, diet: 'veg', cat: 'Dal & Sabzi', aliases: ['sambhar', 'sambar', 'सांभर'] },

    // Roti, Rice & Nashta
    { id: 'roti', name: 'Wheat Roti (Dry)', unit: 'roti', cal: 104, p: 3.1, c: 18.0, f: 1.8, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['roti', 'chapati', 'chappati', 'phulka', 'fulka', 'रोटी', 'चपाती'] },
    { id: 'roti_ghee', name: 'Wheat Roti (with Ghee)', unit: 'roti', cal: 145, p: 3.1, c: 18.0, f: 6.3, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['ghee roti', 'butter roti'] },
    { id: 'millet_roti', name: 'Jowar / Bajra / Ragi Roti', unit: 'roti', cal: 115, p: 3.5, c: 22.0, f: 1.5, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['jowar roti', 'bajra roti', 'ragi roti', 'multigrain roti', 'makki roti'] },
    { id: 'paratha', name: 'Plain / Aloo Paratha', unit: 'paratha', cal: 220, p: 5.0, c: 28.0, f: 9.5, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['paratha', 'parantha', 'aloo paratha', 'पराठा'] },
    { id: 'rice', name: 'Steamed White Rice', unit: 'katori', cal: 195, p: 4.0, c: 42.0, f: 0.5, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['rice', 'chawal', 'chaval', 'white rice', 'chaaval', 'चावल'] },
    { id: 'brown_rice', name: 'Brown Rice', unit: 'katori', cal: 168, p: 3.8, c: 35.0, f: 1.3, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['brown rice', 'ब्राउन राइस'] },
    { id: 'poha', name: 'Poha (with Peanuts)', unit: 'plate', cal: 250, p: 5.5, c: 40.0, f: 7.5, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['poha', 'pohe', 'पोहा'] },
    { id: 'upma', name: 'Rava Upma', unit: 'plate', cal: 240, p: 6.0, c: 36.0, f: 8.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['upma', 'उपमा'] },
    { id: 'idli', name: 'Idli (2 pcs + chutney)', unit: 'serving', cal: 150, p: 5.0, c: 28.0, f: 2.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['idli', 'idly', 'इडली'] },
    { id: 'dosa', name: 'Plain Dosa', unit: 'dosa', cal: 170, p: 4.5, c: 29.0, f: 4.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['dosa', 'डोसा'] },
    { id: 'moong_chilla', name: 'Moong Dal Chilla (1 pc)', unit: 'pc', cal: 120, p: 7.0, c: 14.0, f: 4.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['moong chilla', 'moong dal chilla', 'chilla', 'cheela', 'चीला'] },
    { id: 'besan_chilla', name: 'Besan Chilla (1 pc)', unit: 'pc', cal: 115, p: 6.0, c: 13.0, f: 4.3, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['besan chilla', 'besan cheela', 'बेसन चीला'] },
    { id: 'oats_milk', name: 'Oats with Toned Milk', unit: 'bowl', cal: 310, p: 13.0, c: 44.0, f: 9.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['oats', 'oatmeal', 'daliya', 'dalia', 'ओट्स', 'दलिया'] },
    { id: 'bread', name: 'Multigrain / Brown Bread', unit: 'slice', cal: 80, p: 3.0, c: 14.0, f: 1.3, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['bread', 'brown bread', 'toast', 'ब्रेड'] },
    { id: 'khichdi', name: 'Moong Dal Khichdi', unit: 'bowl', cal: 235, p: 8.0, c: 38.0, f: 5.5, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['khichdi', 'khichri', 'खिचड़ी'] },
    { id: 'veg_pulao', name: 'Veg Pulao / Veg Biryani', unit: 'plate', cal: 280, p: 6.0, c: 46.0, f: 8.0, diet: 'veg', cat: 'Roti, Rice & Nashta', aliases: ['pulao', 'pulav', 'veg biryani', 'पुलाव'] },

    // Dairy, Snacks, Fruits & Drinks
    { id: 'dahi', name: 'Dahi / Plain Curd', unit: 'katori', cal: 95, p: 5.5, c: 7.0, f: 5.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['dahi', 'curd', 'raita', 'दही', 'रायता'] },
    { id: 'milk', name: 'Toned Milk (250ml)', unit: 'glass', baseGrams: 250, cal: 150, p: 8.0, c: 12.0, f: 7.5, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['milk', 'doodh', 'dudh', 'दूध'] },
    { id: 'chaas', name: 'Chaas / Buttermilk', unit: 'glass', cal: 45, p: 2.5, c: 4.0, f: 2.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['chaas', 'chhas', 'buttermilk', 'lassi', 'छाछ'] },
    { id: 'roasted_chana', name: 'Roasted Chana (40g)', unit: 'handful', baseGrams: 40, cal: 145, p: 8.0, c: 22.0, f: 2.5, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['roasted chana', 'bhuna chana', 'chana', 'चना'] },
    { id: 'makhana', name: 'Roasted Makhana (30g)', unit: 'bowl', baseGrams: 30, cal: 115, p: 3.0, c: 21.0, f: 1.8, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['makhana', 'fox nuts', 'मखाना'] },
    { id: 'peanuts', name: 'Roasted Peanuts (30g)', unit: 'handful', baseGrams: 30, cal: 175, p: 7.5, c: 5.0, f: 15.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['peanuts', 'moongfali', 'mungfali', 'मूंगफली'] },
    { id: 'almonds', name: 'Almonds / Badam (10 pcs)', unit: 'serving', cal: 70, p: 2.5, c: 2.5, f: 6.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['almonds', 'badam', 'dry fruits', 'बादाम'] },
    { id: 'peanut_butter', name: 'Peanut Butter (1 tbsp)', unit: 'tbsp', cal: 95, p: 4.0, c: 3.0, f: 8.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['peanut butter', 'pb'] },
    { id: 'banana', name: 'Banana (Kela)', unit: 'pc', cal: 105, p: 1.3, c: 27.0, f: 0.4, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['banana', 'kela', 'kele', 'केला'] },
    { id: 'apple', name: 'Apple (Seb)', unit: 'pc', cal: 95, p: 0.5, c: 25.0, f: 0.3, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['apple', 'seb', 'सेब'] },
    { id: 'papaya', name: 'Papaya (Papita)', unit: 'bowl', cal: 65, p: 0.8, c: 16.0, f: 0.4, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['papaya', 'papita', 'पपीता'] },
    { id: 'salad', name: 'Green Salad (Cucumber/Tomato)', unit: 'bowl', cal: 45, p: 1.8, c: 9.0, f: 0.3, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['salad', 'kheera', 'cucumber', 'सलाद'] },
    { id: 'chai', name: 'Masala Chai (Less Sugar)', unit: 'cup', cal: 65, p: 2.2, c: 8.0, f: 2.6, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['chai', 'tea', 'masala chai', 'चाय'] },
    { id: 'black_coffee', name: 'Black Coffee', unit: 'cup', cal: 5, p: 0.3, c: 0.0, f: 0.0, diet: 'veg', cat: 'Dairy & Snacks', aliases: ['black coffee', 'coffee', 'कॉफी'] },

    // Occasional Non-Veg
    { id: 'chicken_breast', name: 'Grilled Chicken Breast (150g)', unit: '150g', baseGrams: 150, cal: 248, p: 46.5, c: 0.0, f: 5.4, diet: 'nonveg', cat: 'Occasional Non-Veg', aliases: ['chicken breast', 'grilled chicken', 'boiled chicken', 'chicken', 'चिकन'] },
    { id: 'chicken_tikka', name: 'Chicken Tikka (6 pcs)', unit: 'plate', baseGrams: 150, cal: 255, p: 34.0, c: 5.0, f: 11.0, diet: 'nonveg', cat: 'Occasional Non-Veg', aliases: ['chicken tikka', 'tandoori chicken', 'टिक्का'] },
    { id: 'chicken_curry', name: 'Chicken Curry (Home Style)', unit: 'katori', cal: 290, p: 26.0, c: 8.0, f: 17.0, diet: 'nonveg', cat: 'Occasional Non-Veg', aliases: ['chicken curry', 'चिकन करी'] },
    { id: 'grilled_fish', name: 'Grilled Fish / Rohu (150g)', unit: '150g', baseGrams: 150, cal: 210, p: 32.0, c: 0.0, f: 8.5, diet: 'nonveg', cat: 'Occasional Non-Veg', aliases: ['fish', 'machli', 'grilled fish', 'मछली'] }
  ];

  // Calculate BMR, TDEE, Calorie Target, Protein/Macro Targets, BMI & Projected Date
  function calculateTargets(profile) {
    const heightCm = profile.heightCm || ((profile.heightFt * 12 + profile.heightIn) * 2.54);
    const weightKg = Number(profile.currentWeight) || 92;
    const targetKg = Number(profile.targetWeight) || 85;
    const age = Number(profile.age) || 42;
    const isFemale = profile.sex === 'female';

    // Mifflin-St Jeor Equation
    const bmr = Math.round(10 * weightKg + 6.25 * heightCm - 5 * age + (isFemale ? -161 : 5));
    const act = ACTIVITY_MULTIPLIERS[profile.activityLevel] || ACTIVITY_MULTIPLIERS.light;
    const maintenanceCalories = Math.round(bmr * act.factor);

    // Deficit: 1 kg fat ≈ 7700 kcal => daily deficit = weeklyLossKg * 7700 / 7 = weeklyLossKg * 1100
    const rawDeficit = Math.round((Number(profile.weeklyLossKg) || 0) * 1100);
    const floor = isFemale ? 1200 : 1500;
    const calorieTarget = Math.max(floor, maintenanceCalories - rawDeficit);
    const actualDeficit = Math.max(0, maintenanceCalories - calorieTarget);

    // Protein target anchored to goal/target weight for healthy muscle retention at 42
    const refWeight = weightKg > targetKg ? targetKg : weightKg;
    const proteinPerKg = Number(profile.proteinPerKgTarget) || 1.6;
    const proteinTarget = Math.round(refWeight * proteinPerKg);

    // Fats ~25% of target calories, remainder carbs
    const fatCalories = Math.round(calorieTarget * 0.25);
    const fatTarget = Math.round(fatCalories / 9);
    const proteinCalories = proteinTarget * 4;
    const carbCalories = Math.max(200, calorieTarget - proteinCalories - fatCalories);
    const carbTarget = Math.round(carbCalories / 4);

    // BMI
    const hm = heightCm / 100;
    const currentBmi = Number((weightKg / (hm * hm)).toFixed(1));
    const targetBmi = Number((targetKg / (hm * hm)).toFixed(1));

    // Projected days to goal
    const kgToLose = Math.max(0, weightKg - targetKg);
    const weeksToGoal = actualDeficit > 0 && kgToLose > 0 ? Math.ceil((kgToLose * 7700) / (actualDeficit * 7)) : 0;

    return {
      heightCm: Number(heightCm.toFixed(1)),
      bmr,
      maintenanceCalories,
      calorieTarget,
      dailyDeficit: actualDeficit,
      proteinTarget,
      fatTarget,
      carbTarget,
      currentBmi,
      targetBmi,
      kgToLose: Number(kgToLose.toFixed(1)),
      weeksToGoal,
      waterGoalMl: Math.round(weightKg * 35 / 100) * 100
    };
  }

  function bmiCategory(bmi) {
    if (bmi < 18.5) return { label: 'Underweight', tone: 'warning' };
    if (bmi < 25) return { label: 'Normal', tone: 'success' };
    if (bmi < 30) return { label: 'Overweight', tone: 'warning' };
    return { label: 'Obese', tone: 'error' };
  }

  // Hindi/Hinglish word-to-number parser
  const WORD_NUMS = {
    'aadha': 0.5, 'adha': 0.5, 'half': 0.5, 'आधा': 0.5,
    'ek': 1, 'one': 1, 'a': 1, 'an': 1, 'एक': 1,
    'dedh': 1.5, 'डेढ़': 1.5,
    'do': 2, 'two': 2, 'दो': 2,
    'dhai': 2.5, 'ढाई': 2.5,
    'teen': 3, 'tin': 3, 'three': 3, 'तीन': 3,
    'char': 4, 'chaar': 4, 'four': 4, 'चार': 4,
    'paanch': 5, 'panch': 5, 'five': 5, 'पांच': 5, 'पाँच': 5,
    'chhe': 6, 'che': 6, 'six': 6, 'छह': 6,
    'saat': 7, 'seven': 7, 'सात': 7,
    'aath': 8, 'eight': 8, 'आठ': 8
  };

  function parseVoiceCommand(rawText) {
    if (!rawText || !rawText.trim()) return [];
    // Split clauses by Hinglish/English/Hindi conjunctions
    const cleaned = rawText
      .toLowerCase()
      .replace(/maine|aaj|subah|dopahar|raat|ko|khaya|khai|piya|liya|hai|tha|thi|with|aur|and|plus|saath|sath|और|साथ|खाया|खाई|पिया/gi, (m) => {
        if (['with', 'aur', 'and', 'plus', 'और'].includes(m.toLowerCase())) return '|';
        return ' ';
      })
      .replace(/[,;&+]+/g, '|');

    const segments = cleaned.split('|').map((s) => s.trim()).filter(Boolean);
    const results = [];

    for (const seg of segments) {
      // Detect explicit grams/ml (e.g., "100g", "150 gram", "200 ml")
      let gramsMatch = seg.match(/(\d+(?:\.\d+)?)\s*(g|gm|gms|gram|grams|ml|ग्राम)/i);
      let explicitQty = null;
      let explicitGrams = null;

      if (gramsMatch) {
        explicitGrams = parseFloat(gramsMatch[1]);
      } else {
        const numMatch = seg.match(/\b(\d+(?:\.\d+)?)\b/);
        if (numMatch) {
          explicitQty = parseFloat(numMatch[1]);
        } else {
          const tokens = seg.split(/\s+/);
          for (const t of tokens) {
            if (WORD_NUMS[t] !== undefined) {
              explicitQty = WORD_NUMS[t];
              break;
            }
          }
        }
      }

      // Find best matching food (prefer longest alias match)
      let bestFood = null;
      let bestLen = 0;
      for (const food of FOODS) {
        for (const alias of food.aliases) {
          if (seg.includes(alias.toLowerCase()) && alias.length > bestLen) {
            bestFood = food;
            bestLen = alias.length;
          }
        }
      }

      if (bestFood) {
        let qty = 1;
        if (explicitGrams !== null && bestFood.baseGrams) {
          qty = Number((explicitGrams / bestFood.baseGrams).toFixed(2));
        } else if (explicitGrams !== null) {
          // Approximate if item doesn't have baseGrams
          qty = Number(Math.max(0.5, explicitGrams / 150).toFixed(2));
        } else if (explicitQty !== null) {
          qty = explicitQty;
        }
        qty = Math.min(20, Math.max(0.25, qty));

        results.push({
          foodId: bestFood.id,
          name: bestFood.name,
          qty,
          unit: explicitGrams ? `${explicitGrams}g/ml` : `${qty} ${bestFood.unit}`,
          calories: Math.round(bestFood.cal * qty),
          protein: Number((bestFood.p * qty).toFixed(1)),
          carbs: Number((bestFood.c * qty).toFixed(1)),
          fat: Number((bestFood.f * qty).toFixed(1)),
          diet: bestFood.diet
        });
      }
    }

    return results;
  }

  // Parse Samsung Health CSV export (e.g., com.samsung.shealth.tracker.pedometer_day_summary)
  function parseSamsungHealthCsv(csvText) {
    const lines = csvText.split(/\r?\n/).filter((l) => l.trim().length > 0);
    if (lines.length < 2) return null;

    // Samsung Health CSVs often have a metadata first line like "com.samsung.shealth..."
    let headerIdx = 0;
    if (lines[0].toLowerCase().includes('com.samsung.') && lines.length > 2) {
      headerIdx = 1;
    }

    const headers = lines[headerIdx].split(',').map((h) => h.replace(/"/g, '').trim().toLowerCase());
    const findIdx = (names) => headers.findIndex((h) => names.some((n) => h === n || h.includes(n)));

    const stepIdx = findIdx(['step_count', 'steps', 'count']);
    const calIdx = findIdx(['calorie', 'calories', 'active_calorie', 'kcal']);
    const distIdx = findIdx(['distance', 'distance_m']);
    const dateIdx = findIdx(['day_time', 'date', 'start_time', 'create_time', 'timestamp']);

    if (stepIdx === -1) return null;

    const rows = [];
    for (let i = headerIdx + 1; i < lines.length; i++) {
      const cols = lines[i].split(',').map((c) => c.replace(/"/g, '').trim());
      const steps = parseInt(cols[stepIdx], 10);
      if (!isNaN(steps) && steps >= 0) {
        const cal = calIdx !== -1 ? Math.round(parseFloat(cols[calIdx]) || 0) : Math.round(steps * 0.045);
        const distRaw = distIdx !== -1 ? parseFloat(cols[distIdx]) || 0 : steps * 0.78;
        const distKm = distRaw > 100 ? Number((distRaw / 1000).toFixed(2)) : Number(distRaw.toFixed(2));
        const rawDate = dateIdx !== -1 ? cols[dateIdx] : '';
        rows.push({
          date: rawDate ? rawDate.slice(0, 10) : `Day ${i}`,
          steps,
          activeCalories: cal,
          distanceKm: distKm
        });
      }
    }

    if (rows.length === 0) return null;
    // Sort latest first if dates look ISO
    rows.sort((a, b) => (b.date > a.date ? 1 : -1));
    return {
      latest: rows[0],
      recent: rows.slice(0, 7).reverse()
    };
  }

  // Optional Gemini Vision API food photo analysis
  async function analyzePhotoWithGemini(base64DataUrl, apiKey) {
    const [header, b64] = base64DataUrl.split(',');
    const mimeType = (header.match(/data:(.*?);base64/) || [])[1] || 'image/jpeg';

    const prompt = `Aap ek Indian nutrition expert hain. Is food photo ko analyze karo aur JSON array return karo (sirf valid JSON, bina markdown backticks ke):
[{"name": "Food item name in Hinglish", "portion": "e.g. 2 roti / 1 katori", "calories": 180, "protein": 9.0, "carbs": 22.0, "fat": 6.0, "diet": "veg"|"egg"|"nonveg"}]
Quantities realistically estimate karo.`;

    const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [{
          parts: [
            { text: prompt },
            { inline_data: { mime_type: mimeType, data: b64 } }
          ]
        }]
      })
    });

    if (!res.ok) {
      throw new Error(`Gemini API error (${res.status})`);
    }
    const data = await res.json();
    const raw = data?.candidates?.[0]?.content?.parts?.[0]?.text || '[]';
    const cleaned = raw.replace(/```json|```/g, '').trim();
    return JSON.parse(cleaned);
  }

  // Sample photo presets for instant offline demo
  const SAMPLE_PHOTO_MEALS = [
    {
      label: 'Egg Bhurji + 2 Roti + Dahi',
      items: [
        { name: 'Egg Bhurji (2 Eggs)', portion: '1 katori', calories: 225, protein: 13.5, carbs: 5.0, fat: 16.5, diet: 'egg' },
        { name: 'Wheat Roti (Dry)', portion: '2 roti', calories: 208, protein: 6.2, carbs: 36.0, fat: 3.6, diet: 'veg' },
        { name: 'Dahi / Plain Curd', portion: '1 katori', calories: 95, protein: 5.5, carbs: 7.0, fat: 5.0, diet: 'veg' }
      ]
    },
    {
      label: 'Paneer Bhurji + Dal + Salad',
      items: [
        { name: 'Paneer Bhurji', portion: '1 katori', calories: 240, protein: 15.0, carbs: 6.0, fat: 17.0, diet: 'veg' },
        { name: 'Moong Dal (Light)', portion: '1 katori', calories: 150, protein: 10.0, carbs: 21.0, fat: 3.0, diet: 'veg' },
        { name: 'Green Salad', portion: '1 bowl', calories: 45, protein: 1.8, carbs: 9.0, fat: 0.3, diet: 'veg' }
      ]
    },
    {
      label: 'Soya Chunks + Rice + Chaas',
      items: [
        { name: 'Soya Chunks (50g dry)', portion: '1 bowl', calories: 172, protein: 26.0, carbs: 16.0, fat: 0.5, diet: 'veg' },
        { name: 'Steamed White Rice', portion: '1 katori', calories: 195, protein: 4.0, carbs: 42.0, fat: 0.5, diet: 'veg' },
        { name: 'Chaas / Buttermilk', portion: '1 glass', calories: 45, protein: 2.5, carbs: 4.0, fat: 2.0, diet: 'veg' }
      ]
    },
    {
      label: 'Oats + 2 Boiled Eggs + Banana',
      items: [
        { name: 'Oats with Toned Milk', portion: '1 bowl', calories: 310, protein: 13.0, carbs: 44.0, fat: 9.0, diet: 'veg' },
        { name: 'Boiled Egg (Ubla Anda)', portion: '2 eggs', calories: 156, protein: 12.6, carbs: 1.2, fat: 10.6, diet: 'egg' },
        { name: 'Banana (Kela)', portion: '1 pc', calories: 105, protein: 1.3, carbs: 27.0, fat: 0.4, diet: 'veg' }
      ]
    }
  ];

  return {
    DEFAULT_PROFILE,
    ACTIVITY_MULTIPLIERS,
    FOODS,
    SAMPLE_PHOTO_MEALS,
    calculateTargets,
    bmiCategory,
    parseVoiceCommand,
    parseSamsungHealthCsv,
    analyzePhotoWithGemini
  };
})();
