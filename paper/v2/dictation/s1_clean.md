# Section 1 — clean (from `s1_raw.md`)

Rules: punctuation, recognition errors, grammar, colloquial connectors (tone B), citation keys. Sentences and their order are the author's. Fact fixes and my additions are listed at the end; `[?]` = re-dictate.

## Problem Statement

Violations of safety regulations and hygiene instructions lead to massive losses for both companies and their employees. While employees pay with their health, companies suffer from profit losses, multiple fines and product returns.

Worldwide, 395 million people are injured at work every year, and about 3 million workers die from work-related accidents and diseases \citep{ilo2023nearly}. In Kyrgyzstan, between January and September 2025, there were 135 accidents at work, and 51 of them had fatal outcomes. However, state labour inspectors carried out only 935 inspections in that period \citep{economistkg2025injuries}.

Nowadays most facilities have basic cameras and CCTV installed on their sites, but it is impossible to maintain full control when very few people watch them, and not even constantly. Most accidents are reviewed on camera only after something has already happened: someone got injured, or a product got spoiled and had to be returned to the manufacturing facility.

There are several international solutions that partially solve this problem, but they still have their downsides. Some of them require expensive hardware and rely on GPU processing, in other words on graphics cards. Several solutions require their own manufactured cameras for the system to work. In addition, most of them store or pass the recorded data to the cloud, which may be unacceptable for some enterprises and break their internal data privacy rules. Because of all the factors mentioned above, their prices are not affordable for local facilities and enterprises, especially for small and medium-sized businesses.

As for academic prototypes and research, there are several of them, but most still use GPU-based processing and measure their accuracy on single frames, not on video recordings. They also do not focus on the reliability of the alarms that these systems produce.

## Market Research

The clients in the Kyrgyz Republic will be small and medium-sized enterprises: construction companies, factories and manufacturers, and food production facilities. Most of them already have basic cameras and CCTV but still lack automation.

The system will be used by occupational safety and health engineers, sanitary control staff or any other responsible person who monitors the cameras. An IT administrator is also among the target users. Regular employees are not target users; their privacy is protected by blurring their faces and keeping the recordings in the facility's storage.

The main conditions under which the system can work in this market are: it must run on a basic CPU and on already installed cameras; recordings must not leave the facility; employees' faces must be blurred; and the number of false alarms must be acceptable.

The system must not operate at a loss: based on research, on average every unit invested in occupational safety returns 2.2 units \citep{braunig2013rop}.

## Existing Solutions

As mentioned above, existing solutions target rather large enterprises. Intenseye offers per-camera subscriptions but runs on its own devices \citep{intenseye2026ppe}. Protex AI processes video on an edge device on site while sending event metadata and short clips to a cloud platform \citep{protex2026privacy}. viAct also sends event clips and recordings to a cloud dashboard \citep{viact2026edge}. For the commercial systems listed above, pricing is not public, and incident reports come mainly from vendor materials rather than independent evaluations.

A solution existing in Kyrgyzstan is provided by Smart Technologies, but it uses LoRaWAN trackers and detectors instead of video analysis \citep{smartnet2023safety}. It requires giving a special device to each employee and does not use existing cameras.

In addition, there are many free models that detect personal protective equipment, but they are crude and work frame by frame, so there is no filtering or false-alarm handling.

To sum up, several solutions have their place, but for small and medium-sized businesses in Kyrgyzstan each of them still lacks a part that could be crucial.

## Literature Review

### PPE Detection in Construction and Industry

Most computer vision studies focused on personal protective equipment and hygiene rules started with a specific goal and a specific item to recognize. \citet{fang2018detecting} trained a model to spot only missing hard hats, and \citet{wu2019automatic} used a dataset with colour-labelled helmets.

As for the model family that will be used in this project, \citet{nath2020deep} tested three YOLOv3 variants and reached 72.3\% mAP. \citet{wang2021fast} compared eight YOLO models on the Color Helmet and Vest dataset, where YOLOv5x reached 86.55\% mAP. However, these studies only focused on recognizing personal protective items.

Beyond basic bounding boxes, \citet{delhi2020detection} added alarm triggers to YOLOv3, \citet{cheng2022vision} linked PPE checks with worker re-identification, and \citet{sanjeewani2024realtime} deployed SSD MobileNet V2 directly on edge cameras.

Unlike the studies mentioned above, some research focused on a wide variety of protective items, but with a different recognition method: they used specific single checkpoints to analyze the presence and correct wearing of the items being recognized. \citet{vukicevic2022generic} combined pose estimation with MobileNetV2 classifiers across 18 PPE categories, scoring 0.95 accuracy on a dual-GPU workstation. \citet{fan2025enhancing} ran YOLOv5s at a biosafety check station on an RTX 4090 GPU. Both setups monitor a single checkpoint rather than an open work zone, and both note hardware cost and privacy as practical barriers.

### Hygiene Compliance in Food Production

While production facilities and construction sites receive a lot of attention, hygiene compliance in food production is put aside, and there is much less research that studied not just tests but real hardware deployment. \citet{guo2022behavior} paired YOLOv5l with DeepSort to check kitchen staff, reaching 95\% time-constrained accuracy for hats and 96\% for masks. More recently, \citet{alashrafi2025benchmarking} tested nano YOLO models on images of gloves, masks and hairnets, including improperly worn items. Their models reached up to 85.7\% mAP@0.5 on a GPU.

### Object Detection on CPU and Runtime Trade-offs

Papers often label nano or small YOLO models as lightweight, but almost all of their reported speed numbers come from studies that used GPUs. So even though a model may be labelled as lightweight, this does not guarantee real-time speed on the hardware most small and medium-sized enterprises have at their facilities. Practical throughput depends heavily on the CPU inference engine, such as ONNX Runtime or OpenVINO, on quantization and on input resolution under continuous load.

### Tracking and Temporal Filtering Against False Alarms

Single-frame detection fails easily when an employee moves fast, is blocked by equipment or turns away, for example. \citet{vukicevic2022generic} point out that frame-by-frame decisions are too noisy and suggest analysing sequences instead. \citet{cheng2022vision} and \citet{guo2022behavior} added object tracking and time constraints to tie violations to specific workers over a time window. Even though these studies tracked objects and used time constraints to tie violations to an employee, they did not measure the trade-off between cutting false alarms and delaying real alerts.

### Economics of Occupational Safety and Worker Acceptance

Not only employees suffer from accidents, but also enterprises, since accidents can carry heavy financial losses. The ILO estimates that 3.94\% of global GDP is lost to work-related injuries and illnesses \citep{ilo2017coalition}, while a study of 337 firms across 19 countries found an average return of 2.2 units for every unit spent on prevention of such incidents \citep{braunig2013rop}. In Kyrgyzstan, in the first quarter of 2025, compensation payouts exceeded 39 million soms, more than triple the amount of the year before \citep{economistkg2025compensation}.

Video monitoring also changes how people feel at work. A meta-analysis of monitoring shows that intrusive tracking raises employee stress \citep{ravid2023meta}, while safety-focused monitoring, which is mainly about feedback rather than punishment, gets a much warmer acceptance, based on interviews with food industry representatives \citep{evans2023attitudes}.

## Research Gap

Summarizing all the previously mentioned information from existing commercial solutions, Git projects and research made in this sphere, there are several gaps that this project will try to address.

1. The possibility of CPU applications instead of GPU. Most studies test their object detectors on discrete graphics cards, and very few check whether lightweight models can hit real-time speed and good enough accuracy on ordinary hardware: a CPU and basic cameras, which are mainly present and are the only hardware available on most production sites.
2. Even though there are studies that measure end-to-end alert behaviour, they do not measure how much object tracking and time filtering cut false alarms, how many seconds of delay these filters add and how crucial those seconds are.
3. Kyrgyz Republic economic context and understudied facilities. Cost-benefit data for workplaces in Kyrgyzstan is missing, so global return-on-prevention ratios have to be adapted to local budgets and prices. At the same time, food production hygiene gets far less research attention than construction sites.

This project is supposed to close those gaps in one system intended for small and medium-sized businesses in Kyrgyzstan. Instead of asking them to buy a GPU or a cloud subscription, it will run on already available hardware using existing camera feeds.

The software supports two configurable rule sets, one for industrial PPE and another for food-production hygiene, paired with Russian and Kyrgyz interfaces. To make employees comfortable and protect their privacy, faces on incident recordings will be blurred, and a responsible employee will get an alert before any action is applied.

---

## Changes to check

**Facts (fixed — please confirm):**
1. Problem Statement ¶2: "3 million cases that end up with a death" → "about 3 million workers die from work-related accidents and diseases". In the ILO source the 3 million deaths include occupational diseases; they are not a subset of the 395 million injuries. Added "every year" (the figures are annual).
2. Problem Statement ¶2: "935 inspections" → "state labour inspectors carried out only 935 inspections" — the source counts inspections by state labour inspectors.
3. Market Research, 2.2: "returns 2.2 units of profit" → "on average … returns 2.2 units". The source (337 companies, 19 countries) reports an average return on prevention, i.e. economic benefit, not profit.
4. Existing Solutions ¶1: "reported incidents reports" → author's version "incident reports come mainly from vendor materials" (kept).

**My additions:**
- All `\citep{...}` keys (sources from `references.bib`).
- Warehouses and logistics: not in this section by the author's decision. The v2 tables (Facility types in Section 1, Scope in Section 2) still list warehouses — drop that row when moving to `.tex`.

**Author's edits, fixed after (round 2):** "must not be a loss, based on research on average," → "must not operate at a loss: based on research, on average" (idiom + comma splice); "crud" → "crude".

**Recognition fixes (confident):** let the Fatal outcomes alsoever → had fatal outcomes. However; food control → full control; got insurance → got injured; Is there a several / serial Solutions → There are several / Several solutions; is that I required → require … for the system to work; My shirts are → measure their; 30's Republic will go smoke to medium size → in the Kyrgyz Republic will be small and medium-sized; doing companies any factories → construction companies, factories; still do like automation / does like a part → still lack automation / still lacks a part (same pattern: "lack" heard as "like"); house engineers → health engineers; it admin → IT administrator; Protects AI → Protex AI; since even clips → sends event clips; bandzido still use → but it uses; Personal protection equipment → personal protective equipment; video cards → graphics cards (term).

**Tone B:** removed "So", "let's say", "Generally speaking"; "do have" → "have"; "on top of that" → "In addition"; "Speaking of" → "As for"; "Summarizing all of that" → "To sum up".

**Round 3 (Literature Review, Research Gap):**

Facts (fixed — please confirm):
5. Economics ¶1: "Kurdistan" → Kyrgyzstan; "39 million songs" → "exceeded 39 million soms" (source: more than 39 million); "a triple amount" → "more than triple"; "three point nine percent" → 3.94\% (exact figure in the source).
6. Economics ¶2: "punishing tracking raises employee stress" → "intrusive tracking". The meta-analysis (Ravid et al.) finds that monitoring raises stress and that transparent, less intrusive monitoring is accepted better; the punishment vs feedback contrast comes from the interviews (Evans et al.), which the sentence already says. "Analysis" → "meta-analysis" (type of the source).
7. Economics ¶2: "food industry managers" → "food industry representatives" — the source interviewed 12 food-sector representatives, not only managers.
8. Hygiene: "95% accuracy" → "95% time-constrained accuracy" (Guo et al. use this metric, 95.32/96.32 rounded); "reached 85.7%" → "reached up to 85.7%" (best model).

Recognition fixes: FANG 2018 / Wuet 2019 → citation keys; Isn't like … to researchers → Unlike … studies; not that test → not just tests; yellow models → YOLO models; almost of recordings → almost all of their reported; open vinyl wait quantization → OpenVINO, on quantization; single friend detection → single-frame detection; this block → is blocked; I study → a study; songs → soms; sphear → sphere; this gate video cards → discrete graphics cards; every time speed → real-time speed; measure and to end → measure end-to-end; got false alarms → cut false alarms; Is this project is supposed → This project is supposed; neither gpu nor → a GPU or.

Tone B / punctuation: "Speaking of" → "As for"; removed "So" before Vukicevic, "First of all", "second one"; the three gaps as a numbered list; em-dashes → commas (lines 53 and 82 of the raw file).

Resolved by the author (round 3): "Recognition resources" → "recognition method"; "Give her money turning" → "Video monitoring".

**Open:**
- Existing Solutions ¶1 (Protex AI, "For the commercial systems listed above…") stays close to the v2 AI text — author's decision, counted as AI part.
- Missing vs the outline (optional): a short paragraph on camera-based and cloud options (Hikvision DeepinView — hard hat detection inside a smart camera, one task at a time; Amazon Rekognition — checks whether the head/face/hands are covered, frames go to the cloud).
