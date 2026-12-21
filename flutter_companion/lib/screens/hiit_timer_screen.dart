import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../services/hiit_service.dart';

class HiitTimerScreen extends StatefulWidget {
  final String? initialPresetId;

  const HiitTimerScreen({super.key, this.initialPresetId});


  @override
  State<HiitTimerScreen> createState() => _HiitTimerScreenState();
}

class _HiitTimerScreenState extends State<HiitTimerScreen> {
  HiitPreset _selectedPreset = HiitPreset.presets.first;

  TimerPhase _phase = TimerPhase.prepare;
  int _currentRound = 1;
  int _secondsRemaining = 5; // 5s prepare
  bool _isRunning = false;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    if (widget.initialPresetId != null) {
      final found = HiitPreset.presets.firstWhere(
        (p) => p.id == widget.initialPresetId,
        orElse: () => HiitPreset.presets.first,
      );
      _selectedPreset = found;
    }
    _resetTimer();
  }

  void _resetTimer() {
    _timer?.cancel();
    setState(() {
      _isRunning = false;
      _phase = TimerPhase.prepare;
      _currentRound = 1;
      _secondsRemaining = 5;
    });
  }

  void _toggleStartPause() {
    if (_isRunning) {
      _timer?.cancel();
      setState(() => _isRunning = false);
    } else {
      if (_phase == TimerPhase.finished) {
        _resetTimer();
      }
      setState(() => _isRunning = true);
      _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
        _tick();
      });
    }
  }

  void _tick() {
    // Play countdown audio & haptic feedback for last 3 seconds
    if (_secondsRemaining <= 4 && _secondsRemaining > 1) {
      SystemSound.play(SystemSoundType.click);
      HapticFeedback.lightImpact();
    }

    if (_secondsRemaining > 1) {
      setState(() => _secondsRemaining--);
    } else {
      // Phase transition sound & strong haptic alert
      SystemSound.play(SystemSoundType.alert);
      HapticFeedback.heavyImpact();

      if (_phase == TimerPhase.prepare) {
        setState(() {
          _phase = TimerPhase.work;
          _secondsRemaining = _selectedPreset.workSeconds;
        });
      } else if (_phase == TimerPhase.work) {
        if (_currentRound >= _selectedPreset.totalRounds) {
          _timer?.cancel();
          setState(() {
            _phase = TimerPhase.finished;
            _isRunning = false;
            _secondsRemaining = 0;
          });
        } else {
          setState(() {
            _phase = TimerPhase.rest;
            _secondsRemaining = _selectedPreset.restSeconds;
          });
        }
      } else if (_phase == TimerPhase.rest) {
        setState(() {
          _currentRound++;
          _phase = TimerPhase.work;
          _secondsRemaining = _selectedPreset.workSeconds;
        });
      }
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Color _getPhaseColor() {
    switch (_phase) {
      case TimerPhase.prepare:
        return Colors.orangeAccent;
      case TimerPhase.work:
        return Colors.green;
      case TimerPhase.rest:
        return Colors.redAccent;
      case TimerPhase.finished:
        return Colors.blue;
    }
  }

  String _getPhaseText() {
    switch (_phase) {
      case TimerPhase.prepare:
        return 'GET READY';
      case TimerPhase.work:
        return 'WORK!';
      case TimerPhase.rest:
        return 'REST';
      case TimerPhase.finished:
        return 'COMPLETED!';
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final phaseColor = _getPhaseColor();

    return Scaffold(
      appBar: AppBar(
        title: const Text('HIIT & Tabata Timer'),
        centerTitle: true,
        backgroundColor: theme.colorScheme.primaryContainer,
      ),
      body: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          children: [
            // Preset selector chips
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: HiitPreset.presets.map((preset) {
                  final isSelected = _selectedPreset.id == preset.id;
                  return Padding(
                    padding: const EdgeInsets.only(right: 8.0),
                    child: ChoiceChip(
                      label: Text(preset.name),
                      selected: isSelected,
                      onSelected: (selected) {
                        if (selected && !_isRunning) {
                          setState(() => _selectedPreset = preset);
                          _resetTimer();
                        }
                      },
                    ),
                  );
                }).toList(),
              ),
            ),
            const Spacer(),

            // Circular Visual Timer
            Stack(
              alignment: Alignment.center,
              children: [
                SizedBox(
                  width: 240,
                  height: 240,
                  child: CircularProgressIndicator(
                    value: _phase == TimerPhase.finished
                        ? 1.0
                        : (_secondsRemaining /
                            (_phase == TimerPhase.prepare
                                ? 5
                                : _phase == TimerPhase.work
                                    ? _selectedPreset.workSeconds
                                    : _selectedPreset.restSeconds)),
                    strokeWidth: 16,
                    backgroundColor: phaseColor.withOpacity(0.2),
                    valueColor: AlwaysStoppedAnimation<Color>(phaseColor),
                  ),
                ),
                Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      _getPhaseText(),
                      style: TextStyle(
                        fontSize: 24,
                        fontWeight: FontWeight.bold,
                        color: phaseColor,
                        letterSpacing: 1.5,
                      ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      '$_secondsRemaining s',
                      style: const TextStyle(
                        fontSize: 48,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                    const SizedBox(height: 8),
                    Text(
                      _phase == TimerPhase.finished
                          ? 'Great job!'
                          : 'Round $_currentRound of ${_selectedPreset.totalRounds}',
                      style: TextStyle(
                        fontSize: 14,
                        fontWeight: FontWeight.w600,
                        color: theme.textTheme.bodyMedium?.color?.withOpacity(0.7),
                      ),
                    ),
                  ],
                ),
              ],
            ),

            const Spacer(),

            // Timer Controls
            Row(
              mainAxisAlignment: MainAxisAlignment.center,
              children: [
                IconButton.filledTonal(
                  iconSize: 36,
                  icon: const Icon(Icons.refresh),
                  onPressed: _resetTimer,
                ),
                const SizedBox(width: 24),
                FloatingActionButton.large(
                  backgroundColor: phaseColor,
                  onPressed: _toggleStartPause,
                  child: Icon(
                    _isRunning ? Icons.pause : Icons.play_arrow,
                    size: 48,
                    color: Colors.white,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 32),
          ],
        ),
      ),
    );
  }
}
