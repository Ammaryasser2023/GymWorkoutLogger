import 'package:flutter/material.dart';
import '../services/calorie_calculator.dart';

class CalorieCalculatorScreen extends StatefulWidget {
  const CalorieCalculatorScreen({super.key});

  @override
  State<CalorieCalculatorScreen> createState() => _CalorieCalculatorScreenState();
}


class _CalorieCalculatorScreenState extends State<CalorieCalculatorScreen> {
  final _formKey = GlobalKey<FormState>();

  final TextEditingController _ageController = TextEditingController(text: '25');
  final TextEditingController _weightController = TextEditingController(text: '75');
  final TextEditingController _heightController = TextEditingController(text: '175');

  Gender _gender = Gender.male;
  ActivityLevel _activityLevel = ActivityLevel.moderate;
  FitnessGoal _fitnessGoal = FitnessGoal.maintain;

  CalorieResult? _result;

  @override
  void initState() {
    super.initState();
    _calculate();
  }

  void _calculate() {
    if (_formKey.currentState != null && !_formKey.currentState!.validate()) {
      return;
    }

    final age = int.tryParse(_ageController.text) ?? 25;
    final weight = double.tryParse(_weightController.text) ?? 75.0;
    final height = double.tryParse(_heightController.text) ?? 175.0;

    setState(() {
      _result = CalorieCalculator.calculate(
        age: age,
        weightKg: weight,
        heightCm: height,
        gender: _gender,
        activityLevel: _activityLevel,
        goal: _fitnessGoal,
      );
    });
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Scaffold(
      appBar: AppBar(
        title: const Text('Calorie & Macro Calculator'),
        centerTitle: true,
        backgroundColor: theme.colorScheme.primaryContainer,
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16.0),
        child: Form(
          key: _formKey,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              // Header Card
              Card(
                elevation: 2,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                child: Padding(
                  padding: const EdgeInsets.all(16.0),
                  child: Row(
                    children: [
                      CircleAvatar(
                        radius: 28,
                        backgroundColor: theme.colorScheme.primary,
                        child: const Icon(Icons.local_fire_department, color: Colors.white, size: 32),
                      ),
                      const SizedBox(width: 16),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'Gym Companion AI',
                              style: theme.textTheme.titleMedium?.copyWith(
                                fontWeight: FontWeight.bold,
                                color: theme.colorScheme.primary,
                              ),
                            ),
                            const Text(
                              'Calculate your maintenance & goal calories instantly.',
                              style: TextStyle(fontSize: 12, color: Colors.grey),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 16),

              // Inputs Section
              Card(
                elevation: 1,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                child: Padding(
                  padding: const EdgeInsets.all(16.0),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Personal Metrics', style: theme.textTheme.titleSmall?.copyWith(fontWeight: FontWeight.bold)),
                      const SizedBox(height: 12),

                      // Gender Selector
                      SegmentedButton<Gender>(
                        segments: const [
                          ButtonSegment(value: Gender.male, label: Text('Male'), icon: Icon(Icons.male)),
                          ButtonSegment(value: Gender.female, label: Text('Female'), icon: Icon(Icons.female)),
                        ],
                        selected: {_gender},
                        onSelectionChanged: (Set<Gender> newSelection) {
                          setState(() {
                            _gender = newSelection.first;
                          });
                          _calculate();
                        },
                      ),
                      const SizedBox(height: 16),

                      // Age, Weight, Height Row
                      Row(
                        children: [
                          Expanded(
                            child: TextFormField(
                              controller: _ageController,
                              keyboardType: TextInputType.number,
                              decoration: const InputDecoration(
                                labelText: 'Age',
                                suffixText: 'yrs',
                                border: OutlineInputBorder(),
                              ),
                              validator: (val) => (val == null || val.isEmpty) ? 'Required' : null,
                              onChanged: (_) => _calculate(),
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: TextFormField(
                              controller: _weightController,
                              keyboardType: const TextInputType.numberWithOptions(decimal: true),
                              decoration: const InputDecoration(
                                labelText: 'Weight',
                                suffixText: 'kg',
                                border: OutlineInputBorder(),
                              ),
                              validator: (val) => (val == null || val.isEmpty) ? 'Required' : null,
                              onChanged: (_) => _calculate(),
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: TextFormField(
                              controller: _heightController,
                              keyboardType: const TextInputType.numberWithOptions(decimal: true),
                              decoration: const InputDecoration(
                                labelText: 'Height',
                                suffixText: 'cm',
                                border: OutlineInputBorder(),
                              ),
                              validator: (val) => (val == null || val.isEmpty) ? 'Required' : null,
                              onChanged: (_) => _calculate(),
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 16),

                      // Activity Level Dropdown
                      DropdownButtonFormField<ActivityLevel>(
                        value: _activityLevel,
                        decoration: const InputDecoration(
                          labelText: 'Daily Activity Level',
                          border: OutlineInputBorder(),
                          prefixIcon: Icon(Icons.directions_run),
                        ),
                        items: ActivityLevel.values.map((level) {
                          return DropdownMenuItem(
                            value: level,
                            child: Text(level.displayName, style: const TextStyle(fontSize: 13)),
                          );
                        }).toList(),
                        onChanged: (val) {
                          if (val != null) {
                            setState(() => _activityLevel = val);
                            _calculate();
                          }
                        },
                      ),
                      const SizedBox(height: 16),

                      // Fitness Goal Dropdown
                      DropdownButtonFormField<FitnessGoal>(
                        value: _fitnessGoal,
                        decoration: const InputDecoration(
                          labelText: 'Fitness Goal',
                          border: OutlineInputBorder(),
                          prefixIcon: Icon(Icons.fitness_center),
                        ),
                        items: FitnessGoal.values.map((goal) {
                          return DropdownMenuItem(
                            value: goal,
                            child: Text(goal.displayName, style: const TextStyle(fontSize: 13)),
                          );
                        }).toList(),
                        onChanged: (val) {
                          if (val != null) {
                            setState(() => _fitnessGoal = val);
                            _calculate();
                          }
                        },
                      ),
                    ],
                  ),
                ),
              ),

              const SizedBox(height: 16),

              // Results Section
              if (_result != null) ...[
                Card(
                  color: theme.colorScheme.primaryContainer,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
                  child: Padding(
                    padding: const EdgeInsets.all(20.0),
                    child: Column(
                      children: [
                        Text(
                          'YOUR DAILY TARGET',
                          style: TextStyle(
                            fontSize: 12,
                            fontWeight: FontWeight.bold,
                            letterSpacing: 1.2,
                            color: theme.colorScheme.onPrimaryContainer.withOpacity(0.8),
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          '${_result!.targetCalories.round()} kcal / day',
                          style: TextStyle(
                            fontSize: 32,
                            fontWeight: FontWeight.w800,
                            color: theme.colorScheme.primary,
                          ),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          'Maintenance: ${_result!.maintenanceCalories.round()} kcal | BMR: ${_result!.bmr.round()} kcal',
                          style: TextStyle(
                            fontSize: 12,
                            color: theme.colorScheme.onPrimaryContainer.withOpacity(0.7),
                          ),
                        ),
                        const Divider(height: 24),

                        // Macros Row
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceAround,
                          children: [
                            _MacroBadge(
                              label: 'Protein',
                              value: '${_result!.proteinGrams.round()}g',
                              color: Colors.redAccent,
                            ),
                            _MacroBadge(
                              label: 'Carbs',
                              value: '${_result!.carbGrams.round()}g',
                              color: Colors.blueAccent,
                            ),
                            _MacroBadge(
                              label: 'Fats',
                              value: '${_result!.fatGrams.round()}g',
                              color: Colors.orangeAccent,
                            ),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

class _MacroBadge extends StatelessWidget {
  final String label;
  final String value;
  final Color color;

  const _MacroBadge({
    required this.label,
    required this.value,
    required this.color,
  });

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
          decoration: BoxDecoration(
            color: color.withOpacity(0.15),
            borderRadius: BorderRadius.circular(12),
            border: Border.all(color: color, width: 1.5),
          ),
          child: Text(
            value,
            style: TextStyle(
              fontWeight: FontWeight.bold,
              fontSize: 16,
              color: color,
            ),
          ),
        ),
        const SizedBox(height: 4),
        Text(
          label,
          style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: Colors.black87),
        ),
      ],
    );
  }
}
