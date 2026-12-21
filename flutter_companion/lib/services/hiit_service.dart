enum TimerPhase { prepare, work, rest, finished }

class HiitPreset {
  final String id;
  final String name;
  final int workSeconds;
  final int restSeconds;
  final int totalRounds;

  const HiitPreset({
    
    required this.id,
    required this.name,
    required this.workSeconds,
    required this.restSeconds,
    required this.totalRounds,
  });

  static const List<HiitPreset> presets = [
    HiitPreset(
      id: 'tabata',
      name: 'Classic Tabata (4 mins)',
      workSeconds: 20,
      restSeconds: 10,
      totalRounds: 8,
    ),
    HiitPreset(
      id: 'full_body',
      name: 'Full Body HIIT (5 mins)',
      workSeconds: 45,
      restSeconds: 15,
      totalRounds: 5,
    ),
    HiitPreset(
      id: 'cardio_burn',
      name: 'Quick Cardio Burn (6 mins)',
      workSeconds: 30,
      restSeconds: 15,
      totalRounds: 8,
    ),
  ];
}
