Problem Statement


 safety regulations and hygiene instructions violations Lead to a massive losses both from company side and their employees while employees pay for that with their health companies suffer from massive profit losses and multiple fines and product returns.
 In the world there are 385 million people who get injured while they're on their jobs with 3 million cases that end up with a death.   between January and September 2025 there were 135 accidents  and 51 of them let the Fatal outcomes alsoever only 935 inspections in that period 

 nowadays most facilities do have basic cameras and CCTV installed on their working sites but  it is impossible to maintain food control while there is very few people watching them not even constantly and most accidents are usually reviewed on cameras only after something that already happened and some people actually got insurance or a product got spoiled and it is needed to return it to manufacturing facility 

Is there a several International foreign Solutions that do partially solves this problem but they still do have their downsides some of them do require very expensive Hardware and rely on GPU processing or in other words video cards also the serial Solutions who actually have their own manufactured cameras is that I required for their system to work on top of that most of them store or pass the recorded data to Cloud which  for some Enterprises may look unacceptable and break their data privacy internal rules Because of all those factors mentioned about their prices are not very affordable for local facilities and Enterprises especially for a small to medium sized businesses 
Speaking of academic prototypes and researches there are several of them but still most of them do use gpu-based processing and My shirts are accuracy on just one frame not on the video recording also they're not focused on reliability of alarms that those systems will produce 

Market Research
So what are your clients will be 30's Republic will go smoke to medium size Enterprises amongst them will be doing companies any factories and manufacturers and also food producing facilities most of them already do have some basic cameras and CCTV let's say still do like automation 

So the ones who use the system are going to be always Occupational safety and house engineers sanitary control staff  or any other responsible person who is sitting on the cameras also  in Target user there will be it admin. Regular employees are not the target users as their privacy is protected by Blurring their faces And keeping the recordings on the facility storage 

So the main conditions under which the system will be able to perform are It must work basic CPU and already installed default cameras,  recording materials must not leave the facility site employee faces must be blurred and the amount ot false alasrm must be accepatble

Generally speaking any unit that is invested into work safety returns in 2.2 units of profit


Existing Solutions

As already mentioned above existing Solutions Target rather large Enterprises
 Intenseye offers per camera subscriptions but runs on its own devices 
Protects AI processes video on an edge device on site while sending event metadata in short clips to a cloud platform
viAct Also since even clips and recordings to a cloud dashboard
 for listed above commercial systems pricing is not public and reported incidents reports come primarily from vendor materials and independent evaluations

Solution existing in Kyrgyzstan Is provided by Smart Technologies company bandzido still use LoraWan Trackers and detectors instead of video analysis so it does require giving a special device to each employee and does not use existing cameras
 on top of that there a lot of free models that do detect Personal protection equipment but they are cracked and do work frame wise so there no filtering and  false alarms processing 

Summarizing all of that  there are several Solutions that do have a place to be but for  smoke to medium businesses in Kyrgyzstan each one of them still does like a part that  could be crucial

1.4 Literature Review (5 подразделов по 1 абзацу)
PPE Detection in Construction and Industry
Most studies of computer vision that were focused on personal protective equipment and hygiene rules application Were  starting with some specific goal and an item of recognition study FANG 2018 train the model to spot only missing hard hats Wuet 2019 Used data set with color label helmets 
Speaking of a model family that will be used
Nath et al. (2020) tested three YOLOv3 variants and reached 72.3% mAP 
Wang et al. (2021) compared eight YOLO models on the Color Helmet and Vest dataset, where YOLOv5x hit 86.55% mAP 
But they only focused on personal protection items recognition
Beyond basic bounding boxes, Delhi et al. (2020) added alarm triggers to YOLOv3, Cheng et al. (2022) linked PPE checks with worker re-identification, and Sanjeewani et al. (2024) deployed SSD MobileNet V2 directly on edge cameras. 
Unlike mentioned researches there were  ones  that did actually focused on a massive variety of protection items but they had different Recognition resources Isn't like previously mentioned to researchers they used some specific single checkpoints to analyze application or Presence of items which recognition was tested 
Vukicevic et al. (2022) combined pose estimation with MobileNetV2 classifiers across 18 PPE categories, scoring 0.95 accuracy using a dual-GPU workstation 
Fan et al. (2025) ran YOLOv5s at a biosafety check station on an RTX 4090 GPU. 
Both setups monitor a single checkpoint rather than an open work zone, and both note hardware cost and privacy as practical barriers. 



Hygiene Compliance in Food Production

While production facilities and construction sites do receive a lot of attention hygiene compliance in food production is put to the side and there way less research that actually did study not that test but the real Hardware deployment
Guo et al. (2022) paired YOLOv5l with DeepSort to check kitchen staff, reaching 95%  accuracy for hats and 96% for masks. More recently, Alashrafi et al. (2025) tested nano YOLO models on images of gloves, masks, and hairnets—including improperly worn items. Their models reached 85.7% mAP@0.5 with GPU 

Object Detection on CPU and Runtime Trade-offs

Paper often labels Nano or small yellow models as lightweight but almost of recordings of their speed numbers come from studies that did use gpus  so even though the model may be labeled as a lightweight it does not guarantee a real-time speed with a hardware set most of small to medium Enterprises do have at their facilities  practical throughput depends heavily on the CPU inference engine such as onnx runtime or open vinyl wait quantization and input resolution under continuous load

Tracking and Temporal Filtering Against False Alarms

Speaking of single friend detection it is very easy for it to fail when An employee moves fast or this block by equipment or it turns away for example so study Vukicevic et al. (2022) point out that frame-by-frame decisions are too noisy and suggest analysing sequences instead 
Cheng et al. (2022) and Guo et al. (2022) added object tracking and time constraints to tie violations to specific workers over a time window. 
Even though those studies did tracking of objects and used time constraints to tie violations to an employee, they do not measure trade-off between cutting false alarms and delaying real alerts. 

Economics of Occupational Safety and Worker Acceptance
Not only employees do suffer from accidents but also Enterprises since it can carry heavy Financial losses the ILO estimates the three point nine percent of the global GDP is lost just by work related injuries and illnesses while I study of 337 firms across 19 countries found an average return of 2.2 units for every unit spent on prevention of such incidents in Kurdistan in the first quarter of 2025 is a compensation payouts were 39 million songs which is a triple amount of the compensation that was made just last year before that 

Give her money turning also changes how people feel at work and Analysis of when it turning shows that punishing tracking raises employee stress  while safety focused monitoring as it is mainly about a feedback rather than punishments and gets a way warmer  acceptance based on interviews with food in the street managers 

Research GAP

Summarizing all the previously mentioned information from already existing commercial Solutions some git projects and research that were made in this sphear Is there several gaps that this project will try to address

First of all is possibility of CPU applications instead of GPU most of studies test their object detectors on this gate video cards and very few do check lightweight models and if they can hit every time speed and good enough accuracy on ordinary regular Hardware CPU and basic cameras that are mainly present and is an only Hardware available on most of production sites

 second one is that even though There are researches that do measure and to end alert behaviors they do not measure how much object tracking and time filtering got false alarms and how many seconds of delay those filters to add and how crucial are those seconds. 

Kyrgyz Republic economic context and under studied facilities. Cost-benefit data for workplaces in Kyrgyzstan is missing, so global return on prevention ratios have to be adapted to local budgets and prices. At the same time, food production hygiene safety get far less research attention than construction sites. 

Is this project is supposed to close those gaps in one system is it supposed to be used by small and medium size businesses in Kyrgyzstan Instead of asking to buy neither gpu nor cloud subscription it will run on already available hardware using existing camera feeds

The software supports two configurable rule sets—one for industrial PPE and another for food-production hygiene—paired with Russian and Kyrgyz interfaces  in order to make employees comfortable and save their privacy recordings of incidents will have their faces blurred , and a responsible employee will get an alert before any action is applied. 
