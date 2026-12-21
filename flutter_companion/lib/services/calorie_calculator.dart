enum Gender { male, female }

enum ActivityLevel {
  sedentary, // Little or no exercise
  light, // Light exercise 1-3 days/week
  moderate, // Moderate exercise 3-5 days/week
  active, // Heavy exercise 6-7 days/week
  veryActive // Very heavy exercise, physical job
}

extension ActivityLevelExtension on ActivityLevel {
  String get displayName {
    switch (this) {
      case ActivityLevel.sedentary:
        return 'Sedentary (Little/no exercise)';
      case ActivityLevel.light:
        return 'Lightly Active (1-3 days/wk)';
      case ActivityLevel.moderate:
        return 'Moderately Active (3-5 days/wk)';
      case ActivityLevel.active:
        return 'Very Active (6-7 days/wk)';

      case ActivityLevel.veryActive:
        return 'Extra Active (Physical job/2x day)';
    }
  }

  double get multiplier {

    switch (this) {
      case ActivityLevel.sedentary:
        return 1.2;
      case ActivityLevel.light:
        return 1.375;
      case ActivityLevel.moderate:
        return 1.55;
      case ActivityLevel.active:
        return 1.725;
        
      case ActivityLevel.veryActive:
        return 1.9;
    }
  }
}

enum FitnessGoal {
  cut, // Aggressive Fat Loss (-500 kcal)
  mildCut, // Mild Fat Loss (-250 kcal)
  maintain, // Maintain Weight
  mildBulk, // Lean Muscle Gain (+250 kcal)
  bulk // Weight Gain / Muscle Bulk (+500 kcal)
}

extension FitnessGoalExtension on FitnessGoal {
  String get displayName {
    switch (this) {
      case FitnessGoal.cut:
        return 'Weight Loss / Cut (-500 kcal)';
      case FitnessGoal.mildCut:
        return 'Mild Cut (-250 kcal)';
      case FitnessGoal.maintain:
        return 'Maintain Current Weight';
      case FitnessGoal.mildBulk:
        return 'Lean Bulk (+250 kcal)';
      case FitnessGoal.bulk:
        return 'Muscle Bulk (+500 kcal)';
    }
  }

  double get calorieAdjustment {
    switch (this) {
      case FitnessGoal.cut:
        return -500.0;
      case FitnessGoal.mildCut:
        return -250.0;
      case FitnessGoal.maintain:
        return 0.0;
      case FitnessGoal.mildBulk:
        return 250.0;
      case FitnessGoal.bulk:
        return 500.0;
    }
  }
}

class CalorieResult {
  final double bmr;
  final double maintenanceCalories;
  final double targetCalories;
  final double proteinGrams;
  final double carbGrams;
  final double fatGrams;

  CalorieResult({
    required this.bmr,
    required this.maintenanceCalories,
    required this.targetCalories,
    required this.proteinGrams,
    required this.carbGrams,
    required this.fatGrams,
  });
}

class CalorieCalculator {
  static CalorieResult calculate({
    required int age,
    required double weightKg,
    required double heightCm,
    required Gender gender,
    required ActivityLevel activityLevel,
    required FitnessGoal goal,
  }) {
    // Mifflin-St Jeor Equation for BMR
    double bmr;
    if (gender == Gender.male) {
      bmr = (10 * weightKg) + (6.25 * heightCm) - (5 * age) + 5;
    } else {
      bmr = (10 * weightKg) + (6.25 * heightCm) - (5 * age) - 161;
    }

    // TDEE (Maintenance Calories)
    double maintenanceCalories = bmr * activityLevel.multiplier;

    // Target Calories adjusted for goal
    double targetCalories = maintenanceCalories + goal.calorieAdjustment;
    if (targetCalories < 1200) {
      targetCalories = 1200; // Safe minimum floor
    }

    // Macro Split Calculation:
    // Protein: 2.0g per kg of body weight (8 kcal per 2g -> 4 kcal/g)
    double proteinGrams = weightKg * 2.0;
    double proteinCalories = proteinGrams * 4.0;

    // Fat: 25% of target calories (9 kcal/g)
    double fatCalories = targetCalories * 0.25;
    double fatGrams = fatCalories / 9.0;

    // Carbs: Remaining calories (4 kcal/g)
    double carbCalories = targetCalories - (proteinCalories + fatCalories);
    if (carbCalories < 0) carbCalories = 0;
    double carbGrams = carbCalories / 4.0;

    return CalorieResult(
      bmr: bmr,
      maintenanceCalories: maintenanceCalories,
      targetCalories: targetCalories,
      proteinGrams: proteinGrams,
      carbGrams: carbGrams,
      fatGrams: fatGrams,
    );
  }
}
