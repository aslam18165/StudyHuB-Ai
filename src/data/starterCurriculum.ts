import {
  ChapterEntity,
  FlashcardEntity,
  PracticeQuestionEntity,
  StudyActivityDayEntity,
  SubjectEntity,
  SyllabusTopicEntity,
} from '../types/study';

interface SeedChapter {
  number: number;
  title: string;
  summary: string;
  topics: Array<[string, string]>;
}

interface SeedSubject {
  nameBn: string;
  paperLabel: string;
  category: string;
  codeLabel: string;
  chapters: SeedChapter[];
}

export const STARTER_CURRICULUM: SeedSubject[] = [
  {
    nameBn: 'হিসাববিজ্ঞান',
    paperLabel: '১ম পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৫৩',
    chapters: [
      {
        number: 1,
        title: 'হিসাববিজ্ঞান পরিচিতি',
        summary: 'হিসাববিজ্ঞানের ধারণা, উদ্দেশ্য, ব্যবহারকারী ও হিসাব সমীকরণ',
        topics: [
          ['হিসাববিজ্ঞানের ধারণা ও পরিধি', 'হিসাববিজ্ঞান তথ্যব্যবস্থা, অভ্যন্তরীণ ও বাহ্যিক ব্যবহারকারী'],
          ['হিসাব সমীকরণ (A = L + OE)', 'লেনদেনের প্রভাব বিশ্লেষণ, মালিকানাস্বত্বের উপাদান'],
        ],
      },
      {
        number: 2,
        title: 'হিসাবের বইসমূহ',
        summary: 'জাবেদা, খতিয়ান, নগদান বই ও ডেবিট-ক্রেডিট নির্ণয়',
        topics: [
          ['দুতরফা দাখিলা পদ্ধতি ও জাবেদা', 'সাধারণ জাবেদা, বিশেষ জাবেদা ও ডেবিট-ক্রেডিট নীতি'],
          ['খতিয়ান ও নগদান বই', 'টি ছক, চলমান জের ছক, দুঘরা ও তিনঘরা নগদান বই'],
        ],
      },
      {
        number: 3,
        title: 'ব্যাংক সমন্বয় বিবরণী',
        summary: 'নগদান বই ও ব্যাংক বিবরণীর গরমিলের কারণ ও সমন্বয়',
        topics: [
          ['গরমিলের কারণ বিশ্লেষণ', 'বকেয়া চেক, ট্রানজিটে জমা, ব্যাংক চার্জ ও সুদ'],
          ['সমন্বয় বিবরণী প্রস্তুত', 'একক জের ও সংশোধিত জের পদ্ধতি'],
        ],
      },
      {
        number: 4,
        title: 'রেওয়ামিল ও আর্থিক বিবরণী',
        summary: 'রেওয়ামিলের শুদ্ধতা যাচাই, সমন্বয় দাখিলা ও বিশদ আয় বিবরণী',
        topics: [
          ['রেওয়ামিল ও অনিশ্চিত হিসাব', 'ভুল সংশোধনী দাখিলা ও রেওয়ামিলের সীমাবদ্ধতা'],
          ['আর্থিক অবস্থার বিবরণী', 'বিশদ আয় বিবরণী, মালিকানাস্বত্ব ও আর্থিক অবস্থার বিবরণী'],
        ],
      },
    ],
  },
  {
    nameBn: 'হিসাববিজ্ঞান',
    paperLabel: '২য় পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৫৪',
    chapters: [
      {
        number: 1,
        title: 'অব্যবসায়ী প্রতিষ্ঠানের হিসাব',
        summary: 'প্রাপ্তি ও প্রদান হিসাব, আয়-ব্যয় হিসাব ও মূলধন তহবিল',
        topics: [
          ['চাঁদা ও অনুদান সমন্বয়', 'বকেয়া ও অগ্রিম চাঁদার হিসাবায়ন'],
          ['আয়-ব্যয় হিসাব ও উদ্বৃত্তপত্র', 'প্রারম্ভিক মূলধন তহবিল নির্ণয়'],
        ],
      },
      {
        number: 2,
        title: 'অংশীদারি ব্যবসায়ের হিসাব',
        summary: 'লাভ-লোকসান আবণ্টন হিসাব ও অংশীদারদের মূলধন হিসাব',
        topics: [
          ['মূলধন ও উত্তোলনের সুদ', 'চুক্তিপত্র অনুযায়ী আবণ্টন নীতি'],
          ['সুনাম মূল্যায়ন ও পুনর্গঠন', 'নতুন অংশীদার প্রবেশ ও অবসর গ্রহণ'],
        ],
      },
      {
        number: 3,
        title: 'যৌথ মূলধনি কোম্পানির মূলধন ও আর্থিক বিবরণী',
        summary: 'শেয়ার ইস্যু, কোম্পানির আয় বিবরণী ও আর্থিক অবস্থার বিবরণী',
        topics: [
          ['শেয়ার ইস্যু জাবেদা', 'সমহারে, অধিহারে ও অবহারে শেয়ার ইস্যু'],
          ['অনুপাত বিশ্লেষণ', 'তারল্য, মুনাফা অর্জন ও সচ্ছলতা অনুপাত'],
        ],
      },
    ],
  },
  {
    nameBn: 'ব্যবসায় সংগঠন ও ব্যবস্থাপনা',
    paperLabel: '১ম পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৭৭',
    chapters: [
      {
        number: 1,
        title: 'ব্যবসায়ের মৌলিক ধারণা',
        summary: 'শিল্প, বাণিজ্য ও প্রত্যক্ষ সেবার আওতা ও গুরুত্ব',
        topics: [
          ['ব্যবসায়ের প্রকৃতি ও কার্যাবলি', 'উৎপাদন, বণ্টন ও উপযোগ সৃষ্টি'],
          ['ব্যবসায়িক পরিবেশের উপাদান', 'অর্থনৈতিক, সামাজিক, রাজনৈতিক ও আইনগত পরিবেশ'],
        ],
      },
      {
        number: 2,
        title: 'এক-মালিকানা ও অংশীদারি ব্যবসায়',
        summary: 'বৈশিষ্ট্য, গঠন প্রক্রিয়া ও অংশীদারি চুক্তিপত্র',
        topics: [
          ['এক-মালিকানা ব্যবসায়ের উপযোগিতা', 'সুবিধা, সীমাবদ্ধতা ও প্রসারের কারণ'],
          ['অংশীদারি ব্যবসায়ের নিবন্ধন ও বিলোপসাধন', 'অংশীদারদের প্রকারভেদ ও দায়বদ্ধতা'],
        ],
      },
      {
        number: 3,
        title: 'যৌথ মূলধনি ব্যবসায় ও সমবায় সমিতি',
        summary: 'কোম্পানি গঠন, স্মারকলিপি, পরিমেল নিয়মাবলি ও সমবায় নীতি',
        topics: [
          ['স্মারকলিপি ও পরিমেল নিয়মাবলি', 'প্রাইভেট ও পাবলিক লিমিটেড কোম্পানির পার্থক্য'],
          ['সমবায় সমিতির মূলনীতি', 'সমবায়ের প্রকারভেদ ও আর্থ-সামাজিক অবদান'],
        ],
      },
    ],
  },
  {
    nameBn: 'ব্যবসায় সংগঠন ও ব্যবস্থাপনা',
    paperLabel: '২য় পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৭৮',
    chapters: [
      {
        number: 1,
        title: 'ব্যবস্থাপনার ধারণা ও নীতিমালা',
        summary: 'ব্যবস্থাপনার কার্যাবলি ও হেনরি ফেয়লের ১৪টি নীতি',
        topics: [
          ['ব্যবস্থাপনা চক্র', 'পরিকল্পনা, সংগঠন, কর্মীসংস্থান, নির্দেশনা, প্রেষণা ও নিয়ন্ত্রণ'],
          ['বৈজ্ঞানিক ও আধুনিক ব্যবস্থাপনা', 'এফ. ডব্লিউ. টেলর ও হেনরি ফেয়লের অবদান'],
        ],
      },
      {
        number: 2,
        title: 'পরিকল্পনা ও সংগঠন কাঠামো',
        summary: 'পরিকল্পনার প্রকারভেদ ও সংগঠন কাঠামোর ধরণ',
        topics: [
          ['পরিকল্পনার ধাপ ও সীমাবদ্ধতা', 'লক্ষ্য, নীতি, পদ্ধতি, বাজেট ও কৌশল'],
          ['কর্তৃত্ব অর্পণ ও বিকেন্দ্রীকরণ', 'সরলরৈখিক, কার্যভিত্তিক ও ম্যাট্রিক্স সংগঠন'],
        ],
      },
      {
        number: 3,
        title: 'নেতৃত্ব, প্রেষণা ও নিয়ন্ত্রণ',
        summary: 'নেতৃত্বের ধরন, ম্যাসলোর চাহিদা সোপান ও নিয়ন্ত্রণ কৌশল',
        topics: [
          ['প্রেষণা তত্ত্বসমূহ', 'ম্যাসলো, হার্জবার্গ ও ম্যাকগ্রেগরের তত্ত্ব'],
          ['নিয়ন্ত্রণ প্রক্রিয়া', 'আদর্শ মান নির্ণয়, বিচ্যুতি বিশ্লেষণ ও সংশোধন'],
        ],
      },
    ],
  },
  {
    nameBn: 'ফিন্যান্স, ব্যাংকিং ও বিমা',
    paperLabel: '১ম পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৯২',
    chapters: [
      {
        number: 1,
        title: 'অর্থায়নের সূচনা',
        summary: 'অর্থায়নের নীতিমালা, লক্ষ্য ও ব্যবসায় অর্থায়নের ভূমিকা',
        topics: [
          ['মুনাফা সর্বাধিকরণ বনাম সম্পদ সর্বাধিকরণ', 'ঝুঁকি-মুনাফা সমন্বয় ও তারল্য নীতি'],
          ['আর্থিক ব্যবস্থাপকের কার্যাবলি', 'বিনিয়োগ, অর্থায়ন ও লভ্যাংশ সিদ্ধান্ত'],
        ],
      },
      {
        number: 2,
        title: 'অর্থের সময়মূল্য',
        summary: 'ভবিষ্যৎ মূল্য, বর্তমান মূল্য, বার্ষিক বৃত্তি ও কার্যকরী সুদের হার',
        topics: [
          ['চক্রবৃদ্ধিকরণ ও বাট্টাকরণ', 'এককালীন অর্থ ও মিশ্র নগদ প্রবাহের মূল্যায়ন'],
          ['প্রকৃত সুদের হার (EAR)', 'বছরে একাধিকবার চক্রবৃদ্ধির প্রভাব'],
        ],
      },
      {
        number: 3,
        title: 'মূলধন বাজেটিং ও মূলধন ব্যয়',
        summary: 'NPV, IRR, Payback Period এবং WACC নির্ণয়',
        topics: [
          ['বিনিয়োগ মূল্যায়ন কৌশল', 'গড় মুনাফার হার, পরিশোধকাল, নিট বর্তমান মূল্য'],
          ['ভারযুক্ত গড় মূলধন ব্যয় (WACC)', 'ঋণ, অগ্রাধিকার ও সাধারণ শেয়ারের ব্যয়'],
        ],
      },
    ],
  },
  {
    nameBn: 'ফিন্যান্স, ব্যাংকিং ও বিমা',
    paperLabel: '২য় পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৯৩',
    chapters: [
      {
        number: 1,
        title: 'ব্যাংক ব্যবস্থার প্রাথমিক ধারণা ও কেন্দ্রীয় ব্যাংক',
        summary: 'ব্যাংকের শ্রেণিবিভাগ, কেন্দ্রীয় ব্যাংকের ঋণ নিয়ন্ত্রণ পদ্ধতি',
        topics: [
          ['বাণিজ্যিক বনাম কেন্দ্রীয় ব্যাংক', 'তালিকাভুক্ত ব্যাংক ও অর্থনৈতিক উন্নয়নে ভূমিকা'],
          ['ঋণ নিয়ন্ত্রণ নীতি', 'ব্যাংক হার, খোলাবাজার নীতি ও নগদ জমার অনুপাত'],
        ],
      },
      {
        number: 2,
        title: 'ইলেকট্রনিক ব্যাংকিং ও হস্তান্তরযোগ্য ঋণের দলিল',
        summary: 'এটিএম, মোবাইল ব্যাংকিং, চেক ও বিনিময় বিল',
        topics: [
          ['আধুনিক ব্যাংকিং সেবা', 'অনলাইন ব্যাংকিং, RTGS, EFT ও কার্ড সেবা'],
          ['চেকের প্রকারভেদ ও অমর্যাদা', 'বাহক, হুকুম ও দাগকাটা চেকের বৈশিষ্ট্য'],
        ],
      },
      {
        number: 3,
        title: 'বিমার মৌলিক ধারণা',
        summary: 'জীবন বিমা, অগ্নি ও নৌ বিমার নীতিমালা',
        topics: [
          ['বিমাযোগ্য স্বার্থ ও চরম সদ্বিশ্বাস', 'ক্ষতিপূরণ, স্থলাভিষিক্তকরণ ও আনুপাতিক অংশগ্রহণ'],
          ['জীবন ও সাধারণ বিমা', 'প্রিমিয়াম, সমর্পণ মূল্য ও দাবি নিষ্পত্তি'],
        ],
      },
    ],
  },
  {
    nameBn: 'উৎপাদন ব্যবস্থাপনা ও বিপণন',
    paperLabel: '১ম পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৮৬',
    chapters: [
      {
        number: 1,
        title: 'উৎপাদন ও উৎপাদনের উপকরণ',
        summary: 'উপযোগ সৃষ্টি, উৎপাদনশীলতা ও ভূমি-শ্রম-মূলধন-সংগঠন',
        topics: [
          ['উপযোগের প্রকারভেদ', 'রূপগত, স্থানগত, সময়গত, স্বত্বগত ও সেবাগত উপযোগ'],
          ['উৎপাদনশীলতা পরিমাপ', 'মোট, শ্রম, যন্ত্র ও মূলধন উৎপাদনশীলতা'],
        ],
      },
      {
        number: 2,
        title: 'উৎপাদনের মাত্রা ও বিন্যাস',
        summary: 'কারখানার অবস্থান নির্বাচন, পণ্যের মান ব্যবস্থাপনা (TQM)',
        topics: [
          ['কাম্য উৎপাদন মাত্রা', 'অভ্যন্তরীণ ও বাহ্যিক ব্যয় সংকোচ'],
          ['পণ্য বিন্যাস ও মান নিয়ন্ত্রণ', 'ISO মানদণ্ড ও মান চক্র'],
        ],
      },
    ],
  },
  {
    nameBn: 'উৎপাদন ব্যবস্থাপনা ও বিপণন',
    paperLabel: '২য় পত্র',
    category: 'ব্যবসায় শিক্ষা',
    codeLabel: 'নমুনা-২৮৭',
    chapters: [
      {
        number: 1,
        title: 'বিপণন পরিচিতি ও বিপণন পরিবেশ',
        summary: 'প্রয়োজন, অভাব, চাহিদা, বাজারজাতকরণ মিশ্রণ (4P)',
        topics: [
          ['বিপণন মতবাদসমূহ', 'উৎপাদন, পণ্য, বিক্রয়, বিপণন ও সামাজিক বিপণন'],
          ['বিপণন মিশ্রণ (4P)', 'পণ্য, মূল্য, স্থান ও প্রসার কৌশল'],
        ],
      },
      {
        number: 2,
        title: 'পণ্য, মূল্য নির্ধারণ ও বণ্টন প্রণালি',
        summary: 'পণ্যের জীবনচক্র, ব্র্যান্ডিং, প্যাকেজিং ও বিজ্ঞাপন',
        topics: [
          ['পণ্যের জীবনচক্র (PLC)', 'সূচনা, প্রবৃদ্ধি, পূর্ণতা ও পতন স্তর'],
          ['বণ্টন ও প্রসার কৌশল', 'পাইকার, খুচরা বিক্রেতা ও বিক্রয় প্রসার'],
        ],
      },
    ],
  },
  {
    nameBn: 'বাংলা',
    paperLabel: '১ম পত্র',
    category: 'আবশ্যিক',
    codeLabel: 'নমুনা-১০১',
    chapters: [
      {
        number: 1,
        title: 'গদ্য অংশ (পাঠ্যবই অনুযায়ী যাচাই করুন)',
        summary: 'সৃজনশীল ও বহুনির্বাচনি প্রস্তুতির জন্য পাঠ্য গদ্যসমূহ যোগ/যাচাই করুন',
        topics: [
          ['মূলভাব ও লেখক পরিচিতি', 'গদ্যের প্রেক্ষাপট, শব্দার্থ ও চরিত্র বিশ্লেষণ'],
          ['সৃজনশীল অনুশীলন', 'জ্ঞান, অনুধাবন, প্রয়োগ ও উচ্চতর দক্ষতা'],
        ],
      },
      {
        number: 2,
        title: 'পদ্য ও সহপাঠ অংশ',
        summary: 'কবিতা, নাটক ও উপন্যাস বোর্ড সিলেবাস অনুযায়ী যাচাই করুন',
        topics: [
          ['কবিতার মূলভাব ও ছন্দ-অলংকার', 'চরণ বিশ্লেষণ ও সৃজনশীল প্রশ্ন'],
          ['সহপাঠ (উপন্যাস ও নাটক)', 'প্রধান চরিত্র ও ঘটনাপ্রবাহ'],
        ],
      },
    ],
  },
  {
    nameBn: 'বাংলা',
    paperLabel: '২য় পত্র',
    category: 'আবশ্যিক',
    codeLabel: 'নমুনা-১০২',
    chapters: [
      {
        number: 1,
        title: 'বাংলা ব্যাকরণ',
        summary: 'উচ্চারণ রীতি, বানান নিয়ম, সমাস, উপসর্গ ও বাক্যতত্ত্ব',
        topics: [
          ['শব্দ গঠন ও বানান শুদ্ধি', 'বাংলা একাডেমির প্রমিত বানান নিয়ম'],
          ['বাক্য প্রকরণ ও পারিভাষিক শব্দ', 'বাক্য রূপান্তর ও প্রায়োগিক ব্যাকরণ'],
        ],
      },
      {
        number: 2,
        title: 'নির্মিতি অংশ',
        summary: 'আবেদনপত্র, প্রতিবেদন, ভাবসম্প্রসারণ, সংলাপ ও প্রবন্ধ রচনা',
        topics: [
          ['প্রতিবেদন ও পত্রলিখন', 'বাণিজ্যিক পত্র, সংবাদ প্রতিবেদন ও আবেদনপত্র'],
          ['প্রবন্ধ ও ভাবসম্প্রসারণ', 'তথ্যভিত্তিক কাঠামো ও উপস্থাপন'],
        ],
      },
    ],
  },
  {
    nameBn: 'ইংরেজি',
    paperLabel: '১ম ও ২য় পত্র',
    category: 'আবশ্যিক',
    codeLabel: 'নমুনা-১০৭/১০৮',
    chapters: [
      {
        number: 1,
        title: 'Reading Comprehension & Vocabulary',
        summary: 'Seen/Unseen passage, Flow-chart, Summary ও Cloze test',
        topics: [
          ['Passage & Flow-Chart Practice', 'Information transfer and summary writing'],
          ['Cloze Test & Rearranging', 'Context-based vocabulary and cohesion'],
        ],
      },
      {
        number: 2,
        title: 'Grammar & Composition',
        summary: 'Preposition, Right Form of Verbs, Narration, Modifiers ও Essay',
        topics: [
          ['Core Grammar Rules', 'Sentence connectors, modifiers, completing sentences'],
          ['Formal Writing', 'Formal letter, report, paragraph & composition'],
        ],
      },
    ],
  },
  {
    nameBn: 'তথ্য ও যোগাযোগ প্রযুক্তি (ICT)',
    paperLabel: 'আবশ্যিক',
    category: 'আবশ্যিক',
    codeLabel: 'নমুনা-২৭৫',
    chapters: [
      {
        number: 1,
        title: 'বিশ্ব ও বাংলাদেশ প্রেক্ষিত ও কমিউনিকেশন সিস্টেম',
        summary: 'ভার্চুয়াল রিয়েলিটি, AI, বায়োমেট্রিক্স, নেটওয়ার্ক টপোলজি',
        topics: [
          ['ডেটা কমিউনিকেশন ও নেটওয়ার্ক', 'ব্যান্ডউইথ, মাধ্যম, ওয়্যারলেস প্রযুক্তি ও টপোলজি'],
          ['তথ্যপ্রযুক্তির নৈতিকতা ও ব্যবহার', 'ক্লাউড কম্পিউটিং ও সাইবার নিরাপত্তা'],
        ],
      },
      {
        number: 2,
        title: 'সংখ্যা পদ্ধতি, ডিজিটাল ডিভাইস, HTML ও C প্রোগ্রামিং',
        summary: 'রূপান্তর, লজিক গেইট, ওয়েব ডিজাইন ও প্রোগ্রামিং লজিক',
        topics: [
          ['সংখ্যা পদ্ধতি ও লজিক গেইট', 'বাইনারি-হেক্সা রূপান্তর, ২-এর পরিপূরক, মৌলিক ও সার্বজনীন গেইট'],
          ['HTML এবং C প্রোগ্রামিং ও ডেটাবেজ', 'টেবিল, হাইপারলিঙ্ক, লুপ, শর্ত এবং SQL কুয়েরি'],
        ],
      },
    ],
  },
];

export interface StudyDatabaseState {
  subjects: SubjectEntity[];
  chapters: ChapterEntity[];
  topics: SyllabusTopicEntity[];
  flashcards: FlashcardEntity[];
  practiceQuestions: PracticeQuestionEntity[];
  activityDays: StudyActivityDayEntity[];
  nextIds: {
    subject: number;
    chapter: number;
    topic: number;
    flashcard: number;
    question: number;
  };
}

export function buildSeededDatabase(): StudyDatabaseState {
  const subjects: SubjectEntity[] = [];
  const chapters: ChapterEntity[] = [];
  const topics: SyllabusTopicEntity[] = [];

  let subId = 1;
  let chId = 1;
  let topId = 1;

  STARTER_CURRICULUM.forEach((seedSubject, sIdx) => {
    const currentSubId = subId++;
    subjects.push({
      id: currentSubId,
      nameBn: seedSubject.nameBn,
      paperLabel: seedSubject.paperLabel,
      category: seedSubject.category,
      codeLabel: seedSubject.codeLabel,
      displayOrder: sIdx + 1,
      isStarterTemplate: true,
    });

    seedSubject.chapters.forEach((seedChapter, cIdx) => {
      const currentChId = chId++;
      chapters.push({
        id: currentChId,
        subjectId: currentSubId,
        chapterNumber: seedChapter.number,
        titleBn: seedChapter.title,
        summaryBn: seedChapter.summary,
        isCompleted: false,
        isBookmarked: false,
        noteText: '',
        noteUpdatedAt: 0,
        verificationStatus: 'STARTER_UNVERIFIED',
        orderIndex: cIdx + 1,
        priorityLevel: 'NORMAL',
      });

      seedChapter.topics.forEach(([title, subtopics], tIdx) => {
        topics.push({
          id: topId++,
          chapterId: currentChId,
          titleBn: title,
          subtopicsText: subtopics,
          isCompleted: false,
          isBookmarked: false,
          verificationStatus: 'STARTER_UNVERIFIED',
          orderIndex: tIdx + 1,
        });
      });
    });
  });

  return {
    subjects,
    chapters,
    topics,
    flashcards: [],
    practiceQuestions: [],
    activityDays: [],
    nextIds: {
      subject: subId,
      chapter: chId,
      topic: topId,
      flashcard: 1,
      question: 1,
    },
  };
}
