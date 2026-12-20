# RENAMES.md - Orchard Nitro aim engine deobfuscation map

UnidentifiedClass0086 -> com.zyrix.client.aim.AimEngine (1:1 rename, no logic changes).
Support classes: UnidentifiedClass0141 -> TargetAngles, UnidentifiedClass0220 -> AimOffset,
UnidentifiedClass0103 -> AimAdjustment, UnidentifiedClass0195 -> SmoothedAngle,
UnidentifiedClass0430 -> VarianceOscillator, UnidentifiedClass0571 -> HandTremorGenerator,
UnidentifiedClass0155 (+0113/0145) -> AimPointMemory.

Engine external touchpoints now live in AimInterop (rotation apply, attack, friend check,
key input, raycasts, shield/cobweb checks, last-hit tracker, attack lock) and AimMathUtils
(smoothstep, lerpClamped, clampFinite, strengthCurve300/500, isFinite, nearEqual, triRandom,
approachEase, towardTarget, nearEase - was UnidentifiedClass0104/0374/0605/RotationActionController).

## Fields (UnidentifiedClass0086)

| original | deobfuscated |
|---|---|
| field0004 | wanderOffsetX |
| field0005 | yawMouseRemainder |
| field0017 | tremorYaw |
| field0033 | pitchMouseRemainder |
| field0070 | accelDurationTotal |
| field0105 | driftFreqPitch |
| field0240 | engageSlowdownTotal |
| field0267 | accelCurveActive |
| field0282 | overridePitch |
| field0305 | accelDeadzone |
| field0314 | accelEntityId |
| field0417 | accelPitchMix |
| field0575 | twitchYawAmplitude |
| field0610 | engageSlowdownRemaining |
| field0620 | targetDriftPhaseShiftC |
| field0761 | orbitEntityId |
| field0768 | slowWanderPhaseZ |
| field0784 | accelElapsed |
| field0874 | tremorGenerator |
| field0927 | yawOverrideTicks |
| field1047 | approachOffsetYaw |
| field1155 | wanderOffsetY |
| field1209 | curveIntensity |
| field1215 | orbitAmpPitch |
| field1219 | twitchPitchAmplitude |
| field1231 | targetDriftPhaseX |
| field1334 | overrideYaw |
| field1403 | yawVelocity |
| field1452 | accelYawMix |
| field1479 | ACTIVE_ENGINES |
| field1501 | pitchVelocity |
| field1544 | microPauseRemaining |
| field1566 | swayPitchCoupling |
| field1782 | lastFrameStepNano |
| field1847 | accelLastStep |
| field1874 | aimPointMemory |
| field1908 | targetDriftFreqZ |
| field2084 | swayPhasePitch |
| field2180 | swayCurrentPitch |
| field2192 | lockedTargetDistance |
| field2273 | targetDriftPhaseY |
| field2294 | driftPhasePitch |
| field2314 | overshootPitch |
| field2363 | tremorPitch |
| field2424 | orbitPhasePitch |
| field2475 | wanderCountdown |
| field2484 | slowWanderPhaseX |
| field2570 | driftPhaseYaw |
| field2587 | slowWanderFreqY |
| field2588 | targetDriftPhaseShiftB |
| field2624 | lastStepNano |
| field2683 | wanderOffsetZ |
| field2692 | pitchVarianceOscillator |
| field2720 | overrideActive |
| field2782 | yawVarianceOscillator |
| field2892 | restRemaining |
| field3003 | swayFreqYaw |
| field3007 | pitchOverrideTicks |
| field3058 | aimSatisfiedDamping |
| field3139 | lockedTargetId |
| field3205 | orbitFreqPitch |
| field3211 | slowWanderFreqX |
| field3318 | swayPhaseOffset |
| field3366 | smoothedPitchStep |
| field3377 | slowWanderPhaseY |
| field3402 | swayTargetPitch |
| field3428 | driftFreqYaw |
| field3435 | targetDriftFreqY |
| field3450 | silentExpireNano |
| field3520 | twitchElapsed |
| field3618 | frameStepRemainder |
| field3626 | orbitPhaseYaw |
| field3629 | frameStepBaseNano |
| field3632 | microPauseScale |
| field3677 | engageRampElapsed |
| field3903 | swayFreqPitch |
| field3946 | reactionDelayActive |
| field3948 | swayCurrentYaw |
| field3976 | currentAimPoint |
| field4019 | slowWanderFreqZ |
| field4070 | slowWanderSeeded |
| field4099 | targetDriftPhaseZ |
| field4101 | swayDuration |
| field4138 | orbitFreqYaw |
| field4140 | targetDriftSeeded |
| field4190 | swayPhaseYaw |
| field4201 | reactionDelayRemaining |
| field4207 | smoothedYawStep |
| field4341 | swayTargetYaw |
| field4363 | swayElapsed |
| field4366 | currentTargetId |
| field4378 | targetDriftFreqX |
| field4396 | accelStartDistance |
| field4437 | approachOffsetPitch |
| field4456 | blendVarianceOscillator |
| field4549 | targetDriftPhaseShiftA |
| field4653 | twitchDuration |
| field4705 | overshootBias |
| field4713 | swayReferenceDistance |
| field4733 | overshootYaw |
| field4771 | curveDirection |
| field4811 | orbitAmpYaw |
| field4950 | twitchEntityId |
| field4965 | swayEntityId |
| field5007 | restActive |

## Methods (unique)

| original | deobfuscated |
|---|---|
| method0044 | isPerfectlySettled |
| method0096 | legacyResponsivenessAlt |
| method0190 | normalizeStrength300 |
| method0202 | resetAccelCurve |
| method0299 | clearImpulseNoise |
| method0309 | curveDampFactor |
| method0310 | blendAccelStep |
| method0321 | profileScale |
| method0380 | clampPitch |
| method0407 | getAimVelocity |
| method0416 | hashToFloat01 |
| method0519 | microSnapPitch |
| method0535 | silentEngineTick |
| method0605 | forgetTarget |
| method0612 | isDeveloperProfile |
| method0625 | tickReactionDelay |
| method0631 | seededPick3 |
| method0696 | zeroSmoothedSteps |
| method0710 | pitchResponsiveness |
| method0714 | reactionDelaySeconds |
| method0775 | normalizedStrength |
| method0797 | isReactionDelayPending |
| method0798 | resetPointWander |
| method1087 | endSilentRotation |
| method1089 | resetSwayState |
| method1190 | resetFrameAccumulator |
| method1201 | jitterAimPoint |
| method1214 | overshootStep |
| method1234 | smoothnessFactor |
| method1298 | beginAccelCurve |
| method1340 | sampleAccelCurve |
| method1342 | legacyPitchRatio |
| method1385 | hypot |
| method1387 | mouseTurnStep |
| method1415 | accelEnvelope |
| method1483 | isTurboProfile |
| method1563 | restTriggerChance |
| method1582 | closestVisiblePointStable |
| method1583 | moveToward |
| method1603 | clampToEntityBox |
| method1659 | tickSilentEngines |
| method1674 | criticallyDampedStep |
| method1680 | accelDurationFor |
| method1743 | isAccelCurveEngaged |
| method1752 | release |
| method1754 | resetEngagementState |
| method1755 | resetAllState |
| method1766 | computeSmoothTime |
| method1862 | zeroVelocities |
| method1884 | stepIdle |
| method1888 | setMouseRemainder |
| method1954 | resetTwitchState |
| method2011 | legacyResponsiveness |
| method2049 | criticallyDampedStepYawWrapped |
| method2080 | xorshift |
| method2147 | wrapRadians |
| method2237 | reset |
| method2241 | seededLerp |
| method2309 | areBothStandingStill |
| method2323 | isAccelCurveEarly |
| method2337 | startTwitch |

## Methods (overloaded families - renamed per signature)

| original | deobfuscated overloads |
|---|---|
| method0023 | decaySwaySmoothed, maybeMicroPause |
| method0141 | beginSilentRotation, findCandidateDefaultView, submitSilentRotation |
| method0232 | approachSpeedFactor, closestPointOnSegment |
| method0325 | crosshairYieldPoint, findCandidateDefaultView, isPointInBox, quantizeMouseStep, stepJitter |
| method0434 | hasLineOfSight, isCrosshairSatisfied, pitchForVertical, recordExternalRotation, selectAimPoint, stepStableUpperBody, updateOverrideCounters |
| method0516 | findCandidateAtPoint, stepRender |
| method0540 | buildScoredCandidate, closestVisiblePoint, closestVisiblePointStable, secondsSince, speedPowerGain, stepLegacyPoint |
| method0725 | insetBox, isPartAllowedForHit, resolveTargetAngles |
| method0833 | beginSway, driftTargetPoint, isSwayWindow, stepOverrideCounter |
| method0923 | computeOrbitSway, nearestSurfacePoint, pickSmartAimPoint |
| method0938 | applyAccelCurve, effectiveAngleFactor, fixedStepAccumulate, rollEngageSlowdown |
| method1027 | findCandidateInView, squaredDistanceToBox |
| method1101 | beginReactionDelay, computeSway |
| method1114 | buildSatisfiedCandidate, lookDirection, selectAimPointStable, varianceEnvelope |
| method1224 | applyOvershootImpulse, boxSamplePoints, computeTwitch, setCurrentTarget, squaredDistanceFromViewLine |
| method1316 | clampToBox, isZeroStrength, maybeStartAccelCurve, syncLastRotation |
| method1403 | canSwitchTargetTo, computeApproachWobble, isPointReachable, turnTowardPoint |
| method1497 | blockPosHash, targetBlendRate, yawResponsiveness |
| method1686 | computeAimDrift, springStep, stepEngine, wanderPoint |
| method1782 | angleBetweenVectors, initOrbitState, slowBoxWander |
| method1982 | closestPointOnVerticalAxis, stepTick |
| method2069 | projectOntoBox, settleThreshold, underdampedSpringStep |
| method2162 | findCandidateAtPoint, findCandidateFrom, projectFromEyes, signedRandomRange, stepEngaged |
| method2355 | angleErrorTo, applyCurvedPath, maxTurnSpeed |

## KillAura module port notes

- KillAuraModule.java (user deobf) -> com.zyrix.client.categories.combat.KillAura, adapted to the
  Zyrix Module base class and Zyrix setting types.
- 'Aim Parts' multi-select became the booleans 'Aim Head' / 'Aim Chest' / 'Aim Legs'.
- MaceSwap / AutoMace / ShieldBreaker / BreachSwap delegation paths do nothing in Zyrix
  (identical to the original with those modules disabled).
- 'Last hit' targeting tracks the last ATTACK packet locally (AimInterop.getLastHitEntity).
- onClientTick -> Module.onReset (Zyrix game tick), HUD hook -> Module.onRender2D,
  module pass -> inside onReset after the tick step.
- FREELOOK keeps the full state machine + getters; Zyrix has no CombatFreelook camera mixin yet,
  so the camera follows the driven rotation (aim behavior identical).
