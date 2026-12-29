package ke.kotlinke.android254.core.testing.fixtures

/**
 * Hand-written sample data for the fake repositories and for previews. Every value is a valid domain model, and every
 * instant is fixed, so tests get the same data on every run.
 *
 * This object is the public facade. The data itself lives in [PeopleFixtures], [EventFixtures] and
 * [CommunityFixtures], and each name here delegates to the same value there, so the names and types stay the same.
 * Lists are the full set; the named values are the ones tests refer to by name.
 */
object Fixtures {
    // Chapters
    val nairobi = PeopleFixtures.nairobi
    val mombasa = PeopleFixtures.mombasa
    val kisumu = PeopleFixtures.kisumu
    val kampala = PeopleFixtures.kampala
    val online = PeopleFixtures.online
    val chapters = PeopleFixtures.chapters
    val severalChapters = PeopleFixtures.severalChapters

    // Topics
    val compose = PeopleFixtures.compose
    val kotlinMultiplatform = PeopleFixtures.kotlinMultiplatform
    val kotlin = PeopleFixtures.kotlin
    val coroutines = PeopleFixtures.coroutines
    val composeMultiplatform = PeopleFixtures.composeMultiplatform
    val testing = PeopleFixtures.testing
    val architecture = PeopleFixtures.architecture
    val roomAndSqlDelight = PeopleFixtures.roomAndSqlDelight
    val ktorAndNetworking = PeopleFixtures.ktorAndNetworking
    val dependencyInjection = PeopleFixtures.dependencyInjection
    val androidTv = PeopleFixtures.androidTv
    val gradle = PeopleFixtures.gradle
    val aiOnDevice = PeopleFixtures.aiOnDevice
    val performance = PeopleFixtures.performance
    val wearOsAndFoldables = PeopleFixtures.wearOsAndFoldables
    val topics = PeopleFixtures.topics
    val trendingTopics = PeopleFixtures.trendingTopics

    // Tags
    val gdeTag = PeopleFixtures.gdeTag
    val mentorTag = PeopleFixtures.mentorTag
    val speakerTag = PeopleFixtures.speakerTag
    val kmpSpecialistTag = PeopleFixtures.kmpSpecialistTag
    val writerTag = PeopleFixtures.writerTag
    val collaborateTag = PeopleFixtures.collaborateTag

    // Members
    val me = PeopleFixtures.me
    val brian = PeopleFixtures.brian
    val faith = PeopleFixtures.faith
    val kevin = PeopleFixtures.kevin
    val zawadi = PeopleFixtures.zawadi
    val amani = PeopleFixtures.amani
    val wanjiku = PeopleFixtures.wanjiku
    val mercy = PeopleFixtures.mercy
    val achieng = PeopleFixtures.achieng
    val kevinMutua = PeopleFixtures.kevinMutua
    val members = PeopleFixtures.members
    val meCode = PeopleFixtures.meCode
    val memberCodes = PeopleFixtures.memberCodes
    val amaniUpcomingTalk = PeopleFixtures.amaniUpcomingTalk
    val amaniPastTalk = PeopleFixtures.amaniPastTalk
    val memberTalks = PeopleFixtures.memberTalks

    // Venues
    val techHub = EventFixtures.techHub
    val communityHall = EventFixtures.communityHall
    val studyRoom = EventFixtures.studyRoom
    val venues = EventFixtures.venues

    // Speakers
    val amina = EventFixtures.amina
    val faithSpeaker = EventFixtures.faithSpeaker
    val joseph = EventFixtures.joseph
    val speakers = EventFixtures.speakers

    // Sponsors
    val savannaCloud = EventFixtures.savannaCloud
    val pwaniLabs = EventFixtures.pwaniLabs
    val sponsors = EventFixtures.sponsors

    // Events
    val meetup = EventFixtures.meetup
    val fullEvent = EventFixtures.fullEvent
    val openEvent = EventFixtures.openEvent
    val onlineEvent = EventFixtures.onlineEvent
    val pastEvent = EventFixtures.pastEvent
    val cancelledEvent = EventFixtures.cancelledEvent
    val events = EventFixtures.events

    // Sessions
    val openingTalk = EventFixtures.openingTalk
    val teaBreak = EventFixtures.teaBreak
    val testingPanel = EventFixtures.testingPanel
    val onDeviceTalk = EventFixtures.onDeviceTalk
    val meetupSessions = EventFixtures.meetupSessions

    // Tickets
    val meTicket = EventFixtures.meTicket
    val brianTicket = EventFixtures.brianTicket
    val tickets = EventFixtures.tickets

    // Jobs
    val savannaJob = CommunityFixtures.savannaJob
    val pwaniJob = CommunityFixtures.pwaniJob
    val kilimaniJob = CommunityFixtures.kilimaniJob
    val dhowJob = CommunityFixtures.dhowJob
    val mwanzoJob = CommunityFixtures.mwanzoJob
    val closedJob = CommunityFixtures.closedJob
    val jobs = CommunityFixtures.jobs

    // Community
    val connections = CommunityFixtures.connections
    val networkLinks = CommunityFixtures.networkLinks

    // Clock
    val fixedNow = CommunityFixtures.fixedNow

    // Talks
    val draftTalk = CommunityFixtures.draftTalk
    val submittedPanel = CommunityFixtures.submittedPanel
    val acceptedTalk = CommunityFixtures.acceptedTalk
    val submittedTalk = CommunityFixtures.submittedTalk
    val declinedTalk = CommunityFixtures.declinedTalk
    val scheduledTalk = CommunityFixtures.scheduledTalk
    val talkSubmissions = CommunityFixtures.talkSubmissions
    val openTalkMonths = CommunityFixtures.openTalkMonths
    val panelInvitationForMe = CommunityFixtures.panelInvitationForMe
    val expiredInvitationForMe = CommunityFixtures.expiredInvitationForMe

    // Notifications
    val meetupReminder = CommunityFixtures.meetupReminder
    val waitlistPromoted = CommunityFixtures.waitlistPromoted
    val talkAcceptedNotice = CommunityFixtures.talkAcceptedNotice
    val connectionNotice = CommunityFixtures.connectionNotice
    val notifications = CommunityFixtures.notifications
}
