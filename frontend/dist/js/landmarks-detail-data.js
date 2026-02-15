/**
 * 红色地标详细信息数据库
 * 用于动态生成景点详情页面
 */

const LANDMARKS_DETAIL = {
    'kurban': {
        id: 'kurban',
        title: '库尔班·吐鲁木纪念馆',
        englishTitle: 'Kurban Tulum Memorial Hall',
        mainImage: '/travel/images/库尔班·吐鲁木纪念馆0.jpg',
        category: 'memorial',
        
        // 详情简介（支持多段落）
        description: [
            '怀着对毛主席无比感激的心情，库尔班老人产生了一个强烈的愿望——亲眼去见一见"救星"毛主席。他多次想方设法要去北京，准备了自家种的特产，如杏干、桃干、瓜干等，甚至打算骑着毛驴穿越塔克拉玛干沙漠去北京。',
            '库尔班·吐鲁木从一个受尽压迫的农奴，成长为一名受到国家领袖接见的劳动模范，他的人生轨迹本身就是中国共产党民族政策和社会主义制度优越性的生动写照。'
        ],
        
        // 引用/特别强调的文字
        quotes: [
            '这个朴实而坚定的愿望，在当地传为佳话，"库尔班大叔骑着毛驴上北京"的故事也由此流传开来。'
        ],
        
        // 图片集
        gallery: [
            { src: '/travel/images/库尔班·吐鲁木纪念馆0.jpg', caption: '库尔班・吐鲁木纪念馆0' },
            { src: '/travel/images/库尔班·吐鲁木纪念馆1.jpg', caption: '库尔班・吐鲁木纪念馆1' },
            { src: '/travel/images/库尔班·吐鲁木纪念馆2.jpg', caption: '库尔班・吐鲁木纪念馆2' }
        ],
        
        // 侧边栏信息
        location: '新疆和田地区于田县托格日尕孜乡托格日尕孜村',
        openingHours: '周二至周日 10:00–18:00（周一闭馆，节假日以实际公告为准）',
        transportation: '于田县城内乘坐前往托格日尕孜方向的公交/客运车，步行约10分钟可达。',
        value: '通过生平遗物、历史照片与美术作品等展陈，弘扬爱党爱国、民族团结精神。',
        tags: ['民族团结', '红色记忆', '爱国主义教育'],
        relatedLinks: [
            { text: '新中国成立初期南疆故事', url: '/travel/history' },
            { text: '新疆红色地标精选', url: '/travel/landmarks' }
        ]
    },
    
    'malan': {
        id: 'malan',
        title: '和硕县马兰红山军博园',
        englishTitle: 'Malan Red Mountain Military Museum',
        mainImage: '/travel/images/和硕县马兰红山军博园0.jpg',
        category: 'museum',
        
        description: [
            '马兰红山军博园是"两弹一星"研制的重要基地与指挥中心之一，被誉为"马兰精神"的发源地。',
            '这里走出了程开甲、林俊德等多位院士与科技将军。2022年入选首批"科学家精神教育基地"，通过展陈弘扬爱国奉献、追求真理的科学家精神。',
            '位于将军楼后的蛙鸣山内部，军民共同开凿出功能齐全的地下指挥与生活设施，堪称"地下长城"。'
        ],
        
        quotes: [
            '一棵见证"保密夫妻"故事的榆树，记录了那个年代把家国放在首位的无声大爱。',
            '当地牧民曾为国防事业七次搬迁，体现"舍小家为大家"的奉献。'
        ],
        
        gallery: [
            { src: '/travel/images/和硕县马兰红山军博园0.jpg', caption: '和硕县马兰红山军博园0' },
            { src: '/travel/images/和硕县马兰红山军博园1.jpg', caption: '和硕县马兰红山军博园1' },
            { src: '/travel/images/和硕县马兰红山军博园2.jpg', caption: '和硕县马兰红山军博园2' }

        ],
        
        location: '巴音郭楞蒙古自治州和硕县乃仁克尔乡',
        openingHours: '2025年5月全新开放，预约与接待政策以主管单位公告为准（0996-5624661）。',
        transportation: '建议提前咨询交通路线与讲解安排，注意山区天气变化。',
        value: '弘扬"两弹一星"精神和科学家精神，展示国防科技发展历程。',
        tags: ['两弹一星', '科学家精神', '国防科技'],
        relatedLinks: [
            { text: '新疆红色地标精选', url: '/travel/landmarks' }
        ]
    },
    
    'xijun': {
        id: 'xijun',
        title: '中国工农红军西路军进疆纪念馆',
        englishTitle: 'Red Army West Route Army Memorial',
        mainImage: '/travel/images/中国工农红军西路军总支队纪念馆0.jpg',
        category: 'museum',
        
        description: [
            '中国工农红军西路军进疆纪念馆位于新疆哈密市，是为纪念1937年红军西路军余部进入新疆而建立的重要红色教育基地。',
            '1937年，在党中央和八路军总部的关怀下，西路军余部400多人辗转进入新疆，继续为革命事业奋斗。这段历史是中国共产党革命史上的重要篇章。',
            '纪念馆通过大量珍贵的历史文物、图片资料和现代化展陈手段，全景式展现了西路军将士英勇奋战、不怕牺牲的革命精神。'
        ],
        
        quotes: [
            '西路军精神是中国共产党人革命精神谱系的重要组成部分，激励着一代又一代中华儿女为实现民族复兴而奋斗。'
        ],
        
        gallery: [
            { src: '/travel/images/中国工农红军西路军总支队纪念馆0.jpg', caption: '中国工农红军西路军进疆纪念馆0' },
            { src: '/travel/images/中国工农红军西路军总支队纪念馆1.jpg', caption: '中国工农红军西路军进疆纪念馆1' },
            { src: '/travel/images/中国工农红军西路军总支队纪念馆2.jpg', caption: '中国工农红军西路军进疆纪念馆2' }
        ],
        
        location: '新疆维吾尔自治区哈密市伊州区',
        openingHours: '周二至周日 10:00–18:00（周一闭馆）',
        transportation: '哈密市内乘坐1路、2路公交车可达，距离哈密火车站约5公里。',
        value: '弘扬西路军精神，传承革命传统，是重要的爱国主义教育基地。',
        tags: ['红军长征', '革命历史', '爱国主义'],
        relatedLinks: [
            { text: '红色历史时间轴', url: '/travel/history' },
            { text: '新疆红色地标精选', url: '/travel/landmarks' }
        ]
    },
    
    'kelamayi': {
        id: 'kelamayi',
        title: '克拉玛依一号井',
        englishTitle: 'Karamay Oil Well No.1',
        mainImage: '/travel/images/克拉玛依一号井0.jpg',
        category: 'heritage',
        
        description: [
            '克拉玛依一号井是新中国第一个大油田的标志性井位，打破了"中国贫油论"，开创了新疆石油工业的新纪元。',
            '1955年10月29日，黑色的石油从这里喷涌而出，宣告了克拉玛依油田的诞生。这一历史性时刻不仅改变了新疆的命运，也为新中国的工业发展注入了强大动力。',
            '如今，一号井已成为重要的工业遗产和爱国主义教育基地，见证了几代石油人"艰苦奋斗、无私奉献"的创业精神。'
        ],
        
        quotes: [
            '克拉玛依，维吾尔语意为"黑油"，这座因油而生、因油而兴的城市，书写了中国石油工业的辉煌篇章。'
        ],
        
        gallery: [
            { src: '/travel/images/克拉玛依一号井0.jpg', caption: '克拉玛依一号井0' },
            { src: '/travel/images/克拉玛依一号井1.jpg', caption: '克拉玛依一号井1' },
            { src: '/travel/images/克拉玛依一号井2.jpg', caption: '克拉玛依一号井2' }
        ],
        
        location: '新疆维吾尔自治区克拉玛依市克拉玛依区',
        openingHours: '全天开放，展览馆开放时间：9:00–18:00',
        transportation: '克拉玛依市内乘坐公交车可达，也可选择出租车或自驾前往。',
        value: '展示新中国石油工业发展历程，弘扬石油人艰苦创业精神。',
        tags: ['工业遗产', '石油文化', '创业精神'],
        relatedLinks: [
            { text: '新疆红色历史', url: '/travel/history' },
            { text: '更多红色地标', url: '/travel/landmarks' }
        ]
    },
    
    'sanwu': {
        id: 'sanwu',
        title: '第一师阿拉尔市三五九旅屯垦纪念馆',
        englishTitle: '359th Brigade Memorial Hall',
        mainImage: '/travel/images/三五九旅屯垦纪念馆0.jpg',
        category: 'museum',
        
        description: [
            '三五九旅屯垦纪念馆是展示新疆生产建设兵团创业历程的重要场所，纪念王震将军率领三五九旅进疆屯垦戍边的光辉历史。',
            '1949年，响应党中央号召，三五九旅官兵脱下军装、拿起锄头，在茫茫戈壁上开荒造田，建设新疆。他们用青春和汗水在亘古荒原上建起了一座座新城。',
            '纪念馆通过大量实物、图片和多媒体展示，生动再现了"热爱祖国、无私奉献、艰苦创业、开拓进取"的兵团精神。'
        ],
        
        quotes: [
            '"一手拿枪、一手拿镐"，三五九旅将士用实际行动诠释了什么是忠诚、什么是担当、什么是奉献。'
        ],
        
        gallery: [
            { src: '/travel/images/三五九旅屯垦纪念馆0.jpg', caption: '三五九旅屯垦纪念馆0' },
            { src: '/travel/images/三五九旅屯垦纪念馆1.jpg', caption: '三五九旅屯垦纪念馆1' },
            { src: '/travel/images/三五九旅屯垦纪念馆2.jpg', caption: '三五九旅屯垦纪念馆2' }
        ],
        
        location: '新疆生产建设兵团第一师阿拉尔市',
        openingHours: '周二至周日 10:00–18:00（周一闭馆）',
        transportation: '阿拉尔市内乘坐公交车可达，距离阿拉尔机场约20分钟车程。',
        value: '弘扬兵团精神，传承红色基因，展示屯垦戍边伟大事业。',
        tags: ['兵团精神', '屯垦戍边', '红色教育'],
        relatedLinks: [
            { text: '新疆红色历史', url: '/travel/history' },
            { text: '更多兵团景点', url: '/travel/landmarks' }
        ]
    },
    
    'junken': {
        id: 'junken',
        title: '新疆生产建设兵团军垦博物馆',
        englishTitle: 'Xinjiang Production and Construction Corps Museum',
        mainImage: '/travel/images/新疆生产建设兵团军垦博物馆0.jpg',
        category: 'museum',
        
        description: [
            '新疆生产建设兵团军垦博物馆是全面展示兵团历史文化的综合性博物馆，是了解新疆屯垦戍边历史的重要窗口。',
            '博物馆系统展示了从1949年至今，几代兵团人扎根边疆、建设边疆的光辉历程，记录了兵团在维护新疆稳定、促进民族团结、推动经济发展等方面作出的重大贡献。',
            '通过丰富的馆藏文物、历史照片、艺术作品和现代化展陈手段，生动诠释了"热爱祖国、无私奉献、艰苦创业、开拓进取"的兵团精神。'
        ],
        
        quotes: [
            '"献了青春献终身，献了终身献子孙"，这是兵团人最真实的写照，也是最崇高的精神境界。'
        ],
        
        gallery: [
            { src: '/travel/images/新疆生产建设兵团军垦博物馆0.jpg', caption: '新疆生产建设兵团军垦博物馆0' },
            { src: '/travel/images/新疆生产建设兵团军垦博物馆1.jpg', caption: '新疆生产建设兵团军垦博物馆1' },
            { src: '/travel/images/新疆生产建设兵团军垦博物馆2.jpg', caption: '新疆生产建设兵团军垦博物馆2' }
        ],
        
        location: '新疆维吾尔自治区石河子市北四路',
        openingHours: '周二至周日 10:00–18:00（周一闭馆，17:30停止入馆）',
        transportation: '石河子市内乘坐2路、11路、16路公交车可达。',
        value: '全面展示兵团历史文化，弘扬兵团精神，传承红色基因。',
        tags: ['兵团历史', '军垦文化', '博物馆'],
        relatedLinks: [
            { text: '兵团发展史', url: '/travel/history' },
            { text: '更多红色景点', url: '/travel/landmarks' }
        ]
    }
};

// 根据ID获取景点详情
function getLandmarkDetail(id) {
    return LANDMARKS_DETAIL[id] || null;
}

// 获取所有景点ID列表
function getAllLandmarkIds() {
    return Object.keys(LANDMARKS_DETAIL);
}

// 暴露到全局
window.LANDMARKS_DETAIL = LANDMARKS_DETAIL;
window.getLandmarkDetail = getLandmarkDetail;
window.getAllLandmarkIds = getAllLandmarkIds;

