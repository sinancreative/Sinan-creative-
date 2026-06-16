package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          modifier = Modifier
            .fillMaxSize()
            .background(DarkPurpleBg)
        ) { innerPadding ->
          AgencyMainScreen(
            modifier = Modifier.padding(innerPadding)
          )
        }
      }
    }
  }
}

// Data models for the creative presentation
data class ServiceItem(
  val title: String,
  val category: String, // "design", "digital", "media", "all"
  val description: String,
  val icon: ImageVector,
  val features: List<String>
)

data class PortfolioProject(
  val title: String,
  val category: String, // "web", "branding", "social", "video", "campaign"
  val description: String,
  val client: String,
  val outcome: String,
  val accentColor: Color,
  val tags: List<String>,
  val mockInterfaceType: String // "phone", "browser", "tablet"
)

data class ProcessStep(
  val num: String,
  val title: String,
  val description: String,
  val duration: String
)

data class Testimonial(
  val quote: String,
  val author: String,
  val design: String,
  val rating: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgencyMainScreen(modifier: Modifier = Modifier) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val uriHandler = LocalUriHandler.current

  // Scroll state for sticky header and back-to-top trigger
  val scrollState = rememberScrollState()

  val activeTab = remember(scrollState.value, scrollState.maxValue) {
    val scrollVal = scrollState.value
    val maxVal = scrollState.maxValue
    when {
      maxVal == 0 -> "Home"
      scrollVal < maxVal * 0.12f -> "Home"
      scrollVal < maxVal * 0.40f -> "About"
      scrollVal < maxVal * 0.75f -> "Services"
      else -> "Contact"
    }
  }

  // Selected subcategories or filters
  var selectedServiceCategory by remember { mutableStateOf("all") }
  var selectedPortfolioCategory by remember { mutableStateOf("all") }

  // Contact form state
  var clientName by remember { mutableStateOf("") }
  var clientPhone by remember { mutableStateOf("") }
  var clientEmail by remember { mutableStateOf("") }
  var selectedServiceRequired by remember { mutableStateOf("Website Design & Development") }
  var clientMessage by remember { mutableStateOf("") }

  // Interactive contact states
  var isSubmittingInquiry by remember { mutableStateOf(false) }
  var showSuccessDialog by remember { mutableStateOf(false) }
  var lastSubmittedInquiryName by remember { mutableStateOf("") }

  // Interactive modal details state (portfolio details)
  var activeDetailsProject by remember { mutableStateOf<PortfolioProject?>(null) }
  var activeDetailsService by remember { mutableStateOf<ServiceItem?>(null) }

  // Gradient background animation to give interactive depth
  val infiniteTransition = rememberInfiniteTransition(label = "neon_aurora")
  val pulseAnimatedFactor by infiniteTransition.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.15f,
    animationSpec = infiniteRepeatable(
      animation = tween(4000, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "glow_pulse"
  )

  // Hardcoded Lists
  val services = remember {
    listOf(
      ServiceItem(
        "Website Design & Development",
        "design",
        "Sleek visual layouts meets bleeding-edge technology. We code semantic, lightning-fast native and progressive web experiences optimized for modern business conversions.",
        Icons.Default.Code,
        listOf("Jetpack Compose Web", "React & NextJS", "Tailwind Custom Engines", "Vercel Enterprise Edge Routing")
      ),
      ServiceItem(
        "E-Commerce Solutions",
        "design",
        "Turn visitors into loyal loyalists. Custom Shopify blueprints, robust global payment API integrations, and intuitive, check-out flows optimized for extreme retention.",
        Icons.Default.ShoppingCart,
        listOf("Shopify Headless CMS", "Stripe API Infrastructure", "Retention Cart Analytics", "Global Commerce Setup")
      ),
      ServiceItem(
        "Logo & Brand Identity Design",
        "design",
        "Visual storytelling with conceptual precision. We craft beautiful guidelines, logos, and guidelines which establish market authority immediately.",
        Icons.Default.Brush,
        listOf("Visual Signature Design", "Complete Color Standard Systems", "Custom SVG Vector Geometry", "Premium Typography Kits")
      ),
      ServiceItem(
        "Graphic Design",
        "design",
        "Futuristic visual designs for modern devices. High-contrast assets, custom typography, layouts, and print assets styled to dominate competitors.",
        Icons.Default.Palette,
        listOf("High-Impact Editorial Design", "Custom Vector Typography", "Print-Ready Press Guidelines", "Digital Layout Compositions")
      ),
      ServiceItem(
        "Social Media Management",
        "digital",
        "Content with high-level viral metrics. We manage, grow, layout, and copywrite high-growth content campaigns tailored across major networks.",
        Icons.Default.Share,
        listOf("Viral Trend Analytics", "Staggered Content Scheduling", "Direct Community Engagement", "High-Fidelity Grid Styling")
      ),
      ServiceItem(
        "Digital Marketing",
        "digital",
        "Performance marketing designed to scale client revenue. Highly customized programmatic ads, funnel design, and creative micro-targeting setups.",
        Icons.Default.TrendingUp,
        listOf("Meta programmatic Ads Setup", "Google High-Intent Search Ads", "Conversion Tunnel Optimizations", "ROI Dashboard Analytics")
      ),
      ServiceItem(
        "SEO Optimization",
        "digital",
        "Search visibility engineered from the architecture level up. Dynamic on-page optimizations, schematic structural tags, and modern speed configurations.",
        Icons.Default.Search,
        listOf("Semantic Search Architecture", "PageSpeed Index Level A+", "High Authority Link Engines", "Daily Analytics Audit Reporting")
      ),
      ServiceItem(
        "Content Creation",
        "digital",
        "Immersive copy, dynamic graphics, and story frameworks that connect deeply. Crafted specifically to capture visual real-estate in busy feeds.",
        Icons.Default.Edit,
        listOf("Engaging UX Copywriting", "Dynamic Blog Creation Systems", "Interactive Storyboarding", "Visual Asset Compositions")
      ),
      ServiceItem(
        "Photography",
        "media",
        "Editorial and product shots that look stunning. We capture high-contrast imagery capturing your brand in the premium light it deserves.",
        Icons.Default.CameraAlt,
        listOf("Curated Product Commercial Shoots", "Corporate Executive Portraits", "Atmospheric Creative Lighting", "High-Fidelity RAW Grade Editing")
      ),
      ServiceItem(
        "Videography",
        "media",
        "Spectacular digital stories rendered in crisp 4K. Direction, script support, camera operations, on-location cinematic production.",
        Icons.Default.Videocam,
        listOf("Cinematic 4K Master Exports", "High-Impact Product Reels", "Optimized Social Format Promos", "Creative Drone Dynamic Trailing")
      ),
      ServiceItem(
        "Video Editing",
        "media",
        "High-concept kinetic sequencing, smooth timing, and gorgeous creative color palettes. Optimized to maintain user visual engagement.",
        Icons.Default.PlayArrow,
        listOf("Kinetic Fast Cut Syncing", "Professional DaVinci Color Grading", "Immersive Audio Sound Design", "Neon Custom Title Overlay Vectors")
      ),
      ServiceItem(
        "AI-Powered Marketing Solutions",
        "all",
        "Beating-edge automation, custom audience clustering models, AI-driven asset variations, and automated customer funnels designed for 2026.",
        Icons.Default.AutoAwesome,
        listOf("Deep Learning Analytics Models", "AI Variant Creation Systems", "Automated CRM Chat Flow Integrations", "Predictive Trend Mining Engines")
      )
    )
  }

  val choosingFeatures = remember {
    listOf(
      Triple("Creative & Innovative Designs", "Futuristic layouts and gorgeous color styles crafted uniquely for every brand.", Icons.Outlined.Lightbulb),
      Triple("Mobile Responsive Websites", "Always responsive first. Pixel-perfect rendering across mobile, foldables, tablets, and desktop.", Icons.Outlined.Smartphone),
      Triple("SEO Friendly Development", "Built on clean core code to rank highly on search engines from ground zero.", Icons.Outlined.TrendingUp),
      Triple("Fast Delivery", "Agile sprint management ensures rapid time-to-market without compromising visual grade.", Icons.Outlined.Speed),
      Triple("Affordable Pricing", "Scalable solutions that maximize premium design value matching any target budget.", Icons.Outlined.MonetizationOn),
      Triple("Dedicated Support", "Continuous feedback, optimization support, and robust direct channel communications.", Icons.Outlined.SupportAgent),
      Triple("Latest AI Technologies", "Accelerate discovery, analytics, and asset deployment with Gemini pipelines.", Icons.Outlined.AutoAwesome),
      Triple("Result-Driven Strategies", "Every pixel, copy, and vector engineered entirely to hit your performance KPI.", Icons.Outlined.CheckCircle)
    )
  }

  val portfolioProjects = remember {
    listOf(
      PortfolioProject(
        "Zenith E-Commerce",
        "web",
        "A premium next-generation storefront with high-performance animations, gorgeous dark mode, and ultra-fluid 1-tap checkout flow. We designed a minimal aesthetic that showcases luxury apparel.",
        "Zenith Lux Brands",
        "+184% Checkout Conversions",
        RoyalPurple,
        listOf("NextJS", "Stripe API", "Dynamic Filter Engines", "UX Design"),
        "browser"
      ),
      PortfolioProject(
        "Kroma Premium Identity",
        "branding",
        "A completely modernized street-wear corporate identity system featuring clean custom geometry, bespoke typographical layouts, and structured marketing collateral guides.",
        "Kroma Apparel Ltd",
        "Successful Brand Relaunch across 12 countries",
        BrightViolet,
        listOf("Logo Suite", "Style Handbooks", "Custom Vector Packs", "Packaging"),
        "tablet"
      ),
      PortfolioProject(
        "Orbit Interactive Campaign",
        "social",
        "Viral micro-interaction templates and storytelling asset libraries developed to drive organic social outreach. Built around dynamic, colorful aesthetics.",
        "Orbit Global Group",
        "4.8x Lift in Reel Engagements",
        HotPinkAccent,
        listOf("Campaign Copy", "Motion Assets", "Reel Scripts", "Analytics"),
        "phone"
      ),
      PortfolioProject(
        "Velo Cinema Launch",
        "video",
        "A cinematic, fast-cut 4K promotional launch video with immersive sound layering and custom titles styled to highlight state-of-the-art electric bicycles.",
        "Velo Bicycles International",
        "2M+ Video Views in 14 days",
        Color(0xFF10B981),
        listOf("Cinematography", "DaVinci Color Grade", "Sound Synthesis", "4K"),
        "phone"
      ),
      PortfolioProject(
        "Aura AI Funnel",
        "campaign",
        "Automated customer acquisition funnel that utilized audience clusters, semantic ad variants, and algorithmic performance configurations to maximize ROI.",
        "Aura Labs Inc",
        "3.2x Reduction in Customer Acquisition Cost",
        Color(0xFF3B82F6),
        listOf("AI Clustering", "Gemini Copywriting", "Programmatic Ads", "Growth"),
        "browser"
      )
    )
  }

  val processSteps = remember {
    listOf(
      ProcessStep("01", "Discovery", "We deep dive into your market, analyze competitor landscapes, capture internal visual expectations, and set KPI metrics.", "Week 1"),
      ProcessStep("02", "Strategy", "We engineer a technical blueprint, develop high-level narrative themes, outline ad configurations, and finalize the funnel architecture.", "Week 1-2"),
      ProcessStep("03", "Design", "Our team designs breathtaking, futuristic interactive screens, brand identities, and cinematic templates using premium glassmorphism layouts.", "Week 2-3"),
      ProcessStep("04", "Development", "We write clean, semantic, optimized native React/Kotlin code, integrate database modules, execute speed checkpoints, and set responsive grids.", "Week 3-4"),
      ProcessStep("05", "Launch", "We execute intensive A/B speed benchmarks, complete technical search-engine checks, configure custom server edge routing, and launch live.", "Day of Launch"),
      ProcessStep("06", "Growth & Support", "We monitor daily analytics, iterate based on real user conversions, optimize search profiles, and deliver fast visual upgrades.", "Continuous")
    )
  }

  val testimonials = remember {
    listOf(
      Testimonial(
        "Professional service and amazing design quality. Sinan Creative completely redefined our brand strategy and digital interface!",
        "Marcus Vance",
        "CEO of TechNova",
        5
      ),
      Testimonial(
        "Helped our business grow online significantly. Their team excels at marrying bleeding-edge tech with storytelling.",
        "Elena Rostov",
        "Director at Bloom Media",
        5
      ),
      Testimonial(
        "Highly creative and reliable team. Deliverables are always polished, on-time, and outperform every benchmark!",
        "Kevin Drake",
        "Founder of Velo Corp",
        5
      )
    )
  }

  // Neon gradient drawable brush
  val primaryGradient = Brush.linearGradient(
    colors = listOf(RoyalPurple, BrightViolet, HotPinkAccent)
  )

  // Layout rendering (Nested in Box to enable custom ambient radial glow circles in background)
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(DarkPurpleBg)
      .drawBehind {
        // GPU Radial ambient neon lights
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x2A6C3BFF), Color(0x00000000)),
            center = Offset(size.width * 1.1f, size.height * 0.05f),
            radius = size.width * 0.8f * pulseAnimatedFactor
          )
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x1EA855F7), Color(0x00000000)),
            center = Offset(size.width * -0.1f, size.height * 0.4f),
            radius = size.width * 0.9f
          )
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x22F472B6), Color(0x00000000)),
            center = Offset(size.width * 0.8f, size.height * 0.85f),
            radius = size.width * 0.7f * (2.0f - pulseAnimatedFactor)
          )
        )
      }
  ) {
    // 1. Vertical Scrolling Container
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
    ) {

      // Spacer to account for the sticky header
      Spacer(modifier = Modifier.height(72.dp))

      // --- HERO SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 32.dp)
          .testTag("hero_section")
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          // Premium Glow Badge
          Box(
            modifier = Modifier
              .background(Color(0x336C3BFF), CircleShape)
              .border(1.dp, Color(0x4D6C3BFF), CircleShape)
              .padding(horizontal = 16.dp, vertical = 6.dp)
          ) {
            Text(
              text = "YOUR VISION, OUR CREATIVITY",
              color = BrightViolet,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Headline
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "Transforming Ideas",
              color = TextWhite,
              fontSize = 32.sp,
              lineHeight = 36.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Into Powerful",
              style = TextStyle(
                brush = Brush.linearGradient(listOf(RoyalPurple, BrightViolet, HotPinkAccent)),
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
              )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Digital Realities.",
              color = TextWhite,
              fontSize = 32.sp,
              lineHeight = 36.sp,
              fontWeight = FontWeight.Black,
              textAlign = TextAlign.Center
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Subheading
          Text(
            text = "We help premium brands grow through AI-powered marketing and stunning web development.",
            color = TextMuted,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
          )

          Spacer(modifier = Modifier.height(28.dp))

          // Action Buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Button(
              onClick = {
                // Smooth scroll to the contact form at bottom
                coroutineScope.launch {
                  scrollState.animateScrollTo(scrollState.maxValue)
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
              contentPadding = PaddingValues(),
              modifier = Modifier
                .height(48.dp)
                .weight(1f)
                .maxSizeWidthIn(max = 160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(primaryGradient)
                .testTag("get_started_button"),
            ) {
              Text(
                "Get Started",
                color = TextWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
            }

            Spacer(modifier = Modifier.width(12.dp))

            OutlinedButton(
              onClick = {
                // Scroll to portfolio section
                coroutineScope.launch {
                  // Rough estimation of portfolio section position
                  scrollState.animateScrollTo(1450.dp.value.toInt())
                }
              },
              border = BorderStroke(1.dp, BrightViolet),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
              modifier = Modifier
                .height(48.dp)
                .weight(1f)
                .maxSizeWidthIn(max = 160.dp)
                .testTag("view_portfolio_button"),
              shape = RoundedCornerShape(24.dp)
            ) {
              Text(
                "Portfolio",
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = TextWhite
              )
            }
          }

          // --- SERVICES PREVIEW ROW (OUR EXPERTISE) ---
          Spacer(modifier = Modifier.height(40.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = "OUR EXPERTISE",
              fontSize = 10.sp,
              color = TextWhite.copy(alpha = 0.4f),
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.width(16.dp))
            Box(
              modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(TextWhite.copy(alpha = 0.1f))
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            // Expertise Card 1
            Box(
              modifier = Modifier
                .width(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x1A1B0B3C))
                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                .padding(20.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .background(Color(0x22A855F7), CircleShape)
                    .border(0.5.dp, Color(0x44A855F7), CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = null,
                    tint = BrightViolet,
                    modifier = Modifier.size(18.dp)
                  )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                  text = "Web Development",
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Scalable, SEO-ready architectures.",
                  color = TextMuted.copy(alpha = 0.8f),
                  fontSize = 11.sp,
                  lineHeight = 15.sp
                )
              }
            }

            // Expertise Card 2
            Box(
              modifier = Modifier
                .width(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x1A1B0B3C))
                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                .padding(20.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .background(Color(0x22F472B6), CircleShape)
                    .border(0.5.dp, Color(0x44F472B6), CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = HotPinkAccent,
                    modifier = Modifier.size(18.dp)
                  )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                  text = "AI Marketing",
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Data-driven growth hacks.",
                  color = TextMuted.copy(alpha = 0.8f),
                  fontSize = 11.sp,
                  lineHeight = 15.sp
                )
              }
            }

            // Expertise Card 3
            Box(
              modifier = Modifier
                .width(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x1A1B0B3C))
                .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(16.dp))
                .padding(20.dp)
            ) {
              Column {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .background(Color(0x226C3BFF), CircleShape)
                    .border(0.5.dp, Color(0x446C3BFF), CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Brush,
                    contentDescription = null,
                    tint = RoyalPurple,
                    modifier = Modifier.size(18.dp)
                  )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                  text = "Brand Design",
                  color = TextWhite,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Distinctive visual guidelines.",
                  color = TextMuted.copy(alpha = 0.8f),
                  fontSize = 11.sp,
                  lineHeight = 15.sp
                )
              }
            }
          }
        }
      }

      // --- ABOUT US SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("about_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "About Sinan Creative", subtitle = "YOUR VISION, OUR CREATIVITY")

          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Sinan Creative is a modern creative agency dedicated to helping businesses establish a strong digital presence. We combine creativity, technology, and strategy to create impactful brands, stunning websites, and effective marketing campaigns that drive measurable results.",
              color = TextWhite,
              fontSize = 15.sp,
              lineHeight = 24.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              text = "Our mission is to empower businesses with innovative digital solutions that inspire audiences and accelerate growth. By blending cutting-edge artificial intelligence systems with artisanal human craftsmanship, we craft custom, high-converting pipelines that set clients apart from competitors.",
              color = TextMuted,
              fontSize = 14.sp,
              lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Short Brand value tags
            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf("Premium Aesthetic", "Hyper responsive", "Futuristic Tech", "Artisanal Focus").forEach { tag ->
                Box(
                  modifier = Modifier
                    .background(Color(0x336C3BFF), RoundedCornerShape(4.dp))
                    .border(0.5.dp, Color(0x66A855F7), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(text = tag, color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
              }
            }
          }
        }
      }

      // --- SERVICES SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("services_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Our Specialized Services", subtitle = "TAILORED CREATIVE SOLUTIONS")

          // Filter tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              "all" to "All Solutions",
              "design" to "Design & Brand",
              "digital" to "Digital & SEO",
              "media" to "Film & Photo"
            ).forEach { (catId, catLabel) ->
              val isSelected = selectedServiceCategory == catId
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .background(if (isSelected) RoyalPurple else Color(0x331B0B3C))
                  .border(
                    width = 1.dp,
                    color = if (isSelected) HotPinkAccent else Color(0x22A855F7),
                    shape = RoundedCornerShape(20.dp)
                  )
                  .clickable { selectedServiceCategory = catId }
                  .padding(horizontal = 16.dp, vertical = 8.dp)
              ) {
                Text(
                  text = catLabel,
                  color = if (isSelected) TextWhite else TextMuted,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
              }
            }
          }

          // Filtered services rendering
          val filteredServices = services.filter {
            selectedServiceCategory == "all" || it.category == selectedServiceCategory
          }

          filteredServices.forEach { service ->
            GlassCard(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clickable { activeDetailsService = service }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
              ) {
                Box(
                  modifier = Modifier
                    .size(44.dp)
                    .background(Color(0x33A855F7), CircleShape)
                    .border(1.dp, BrightViolet, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = service.icon,
                    contentDescription = service.title,
                    tint = TextWhite,
                    modifier = Modifier.size(20.dp)
                  )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = service.title,
                    color = TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = service.description,
                    color = TextMuted,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 4.dp)
                  )
                }

                Icon(
                  imageVector = Icons.Default.ChevronRight,
                  contentDescription = "Expand",
                  tint = BrightViolet,
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }
        }
      }

      // --- WHY CHOOSE US ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("why_choose_us_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Why Choose Us", subtitle = "THE SINAN ADVANTAGE")

          // Stats Layout (Row of cards)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x226C3BFF))
                .border(1.dp, Color(0x446C3BFF), RoundedCornerShape(12.dp))
                .padding(16.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("99%", color = HotPinkAccent, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text("Success Rate", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium)
              }
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x22A855F7))
                .border(1.dp, Color(0x44A855F7), RoundedCornerShape(12.dp))
                .padding(16.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("150+", color = BrightViolet, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text("Brands Scaled", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Medium)
              }
            }
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x22F472B6))
                .border(1.dp, Color(0x44F472B6), RoundedCornerShape(12.dp))
                .padding(16.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("24/7", color = TextWhite, fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text("Direct Support", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
              }
            }
          }

          // List details
          choosingFeatures.forEach { (featTitle, featDesc, featIcon) ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
              verticalAlignment = Alignment.Top
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .background(Color(0x22A855F7), CircleShape)
                  .border(0.5.dp, Color(0x44A855F7), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = featIcon,
                  contentDescription = featTitle,
                  tint = HotPinkAccent,
                  modifier = Modifier.size(18.dp)
                )
              }

              Spacer(modifier = Modifier.width(16.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = featTitle,
                  color = TextWhite,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = featDesc,
                  color = TextMuted,
                  fontSize = 13.sp,
                  lineHeight = 18.sp,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }
            }
          }
        }
      }

      // --- PORTFOLIO SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("portfolio_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Featured Masterpieces", subtitle = "PORTFOLIO PREVIEW")

          // Filter tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              "all" to "All Projects",
              "web" to "Web Dev",
              "branding" to "Branding",
              "social" to "Social Media",
              "video" to "Video Prod",
              "campaign" to "Campaigns"
            ).forEach { (catId, catLabel) ->
              val isSelected = selectedPortfolioCategory == catId
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(20.dp))
                  .background(if (isSelected) BrightViolet else Color(0x331B0B3C))
                  .border(
                    width = 1.dp,
                    color = if (isSelected) HotPinkAccent else Color(0x22A855F7),
                    shape = RoundedCornerShape(20.dp)
                  )
                  .clickable { selectedPortfolioCategory = catId }
                  .padding(horizontal = 16.dp, vertical = 8.dp)
              ) {
                Text(
                  text = catLabel,
                  color = if (isSelected) TextWhite else TextMuted,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
              }
            }
          }

          // Project previews list
          val filteredProjects = portfolioProjects.filter {
            selectedPortfolioCategory == "all" || it.category == selectedPortfolioCategory
          }

          filteredProjects.forEach { project ->
            GlassCard(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clickable { activeDetailsProject = project }
            ) {
              // Mock Interface Screen Frame
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(130.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color(0xFF0F0422))
                  .border(1.dp, project.accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                  .padding(12.dp)
              ) {
                // UI Frame Drawing (Simulating a beautiful app/web mock)
                Canvas(modifier = Modifier.fillMaxSize()) {
                  // Device browser header path
                  if (project.mockInterfaceType == "browser") {
                    drawRect(
                      color = Color(0xFF1E1535),
                      size = Size(size.width, 16.dp.toPx())
                    )
                    drawCircle(Color(0xFFFF5F56), 3.dp.toPx(), Offset(10.dp.toPx(), 8.dp.toPx()))
                    drawCircle(Color(0xFFFFBD2E), 3.dp.toPx(), Offset(18.dp.toPx(), 8.dp.toPx()))
                    drawCircle(Color(0xFF27C93F), 3.dp.toPx(), Offset(26.dp.toPx(), 8.dp.toPx()))
                  } else if (project.mockInterfaceType == "tablet") {
                    drawRoundRect(
                      color = Color(0xFF241641),
                      size = Size(100.dp.toPx(), size.height),
                      cornerRadius = CornerRadius(6.dp.toPx())
                    )
                  }

                  // Simulated cards/charts
                  drawRoundRect(
                    color = project.accentColor.copy(alpha = 0.25f),
                    topLeft = Offset(40.dp.toPx(), 30.dp.toPx()),
                    size = Size(80.dp.toPx(), 45.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx())
                  )
                  drawRoundRect(
                    color = Color(0xFF2E1C55),
                    topLeft = Offset(130.dp.toPx(), 30.dp.toPx()),
                    size = Size(size.width - 140.dp.toPx(), 18.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx())
                  )
                  drawRoundRect(
                    color = Color(0xFF1F123C),
                    topLeft = Offset(130.dp.toPx(), 55.dp.toPx()),
                    size = Size(size.width - 190.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                  )
                  drawRoundRect(
                    color = Color(0xFF1F123C),
                    topLeft = Offset(130.dp.toPx(), 72.dp.toPx()),
                    size = Size(size.width - 160.dp.toPx(), 12.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx())
                  )

                  // Bottom indicator / accent lines
                  drawLine(
                    color = project.accentColor,
                    start = Offset(0f, size.height - 4.dp.toPx()),
                    end = Offset(size.width, size.height - 4.dp.toPx()),
                    strokeWidth = 3.dp.toPx()
                  )
                }

                // Inner badge
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .background(project.accentColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(
                    text = project.outcome,
                    color = TextWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              Spacer(modifier = Modifier.height(14.dp))

              Text(
                text = project.title,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
              )

              Text(
                text = "Client: ${project.client}",
                color = HotPinkAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
              )

              Text(
                text = project.description,
                color = TextMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp)
              )

              Spacer(modifier = Modifier.height(12.dp))

              // Project Tag chips
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                project.tags.forEach { tag ->
                  Box(
                    modifier = Modifier
                      .background(Color(0xFF0F0422), RoundedCornerShape(6.dp))
                      .border(0.5.dp, Color(0x33A855F7), RoundedCornerShape(6.dp))
                      .padding(horizontal = 8.dp, vertical = 3.dp)
                  ) {
                    Text(text = tag, color = TextMuted, fontSize = 10.sp)
                  }
                }
              }

              Spacer(modifier = Modifier.height(12.dp))

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  "Interactive Details",
                  color = BrightViolet,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.Default.ArrowForward,
                  contentDescription = "Expand details",
                  tint = BrightViolet,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      // --- WORK PROCESS TIMELINE ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("work_process_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Our Execution Strategy", subtitle = "THE 6-STEP PROCESS TIMELINE")

          processSteps.forEachIndexed { idx, step ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
              verticalAlignment = Alignment.Top
            ) {
              // Timeline connector dots drawing
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(44.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .background(Color(0xFF0F0422), CircleShape)
                    .border(2.dp, RoyalPurple, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = step.num,
                    color = HotPinkAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                  )
                }

                if (idx < processSteps.size - 1) {
                  // Standard connector line
                  Box(
                    modifier = Modifier
                      .width(2.dp)
                      .height(60.dp)
                      .background(
                        Brush.verticalGradient(
                          listOf(RoyalPurple, BrightViolet)
                        )
                      )
                  )
                }
              }

              Spacer(modifier = Modifier.width(16.dp))

              GlassCard(modifier = Modifier.weight(1f)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = step.title,
                    color = TextWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Box(
                    modifier = Modifier
                      .background(Color(0xFF0F0422), CircleShape)
                      .border(0.5.dp, Color(0x33A855F7), CircleShape)
                      .padding(horizontal = 8.dp, vertical = 3.dp)
                  ) {
                    Text(
                      text = step.duration,
                      color = TextMuted,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                  text = step.description,
                  color = TextMuted,
                  fontSize = 13.sp,
                  lineHeight = 18.sp
                )
              }
            }
          }
        }
      }

      // --- TESTIMONIALS SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("testimonials_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Client Endorsements", subtitle = "REAL FEEDBACK")

          testimonials.forEach { testimonial ->
            GlassCard(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
            ) {
              // 5 Stars layout
              Row(
                modifier = Modifier.padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                repeat(testimonial.rating) {
                  Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = "Rating",
                    tint = HotPinkAccent,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }

              Text(
                text = "\"${testimonial.quote}\"",
                color = TextWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 22.sp
              )

              Spacer(modifier = Modifier.height(14.dp))

              Row(verticalAlignment = Alignment.CenterVertically) {
                // Generates initial avatar
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .background(Color(0x33A855F7), CircleShape)
                    .border(1.dp, BrightViolet, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = testimonial.author.first().toString(),
                    color = TextWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                  )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                  Text(
                    text = testimonial.author,
                    color = TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = testimonial.design,
                    color = TextMuted,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }
        }
      }

      // --- CONTACT FORM SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 24.dp)
          .testTag("contact_section")
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          SectionTitle(title = "Launch Your Project", subtitle = "CONTACT SINAN CREATIVE")

          // Location details card
          GlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 16.dp)
          ) {
            Text(
              "Direct Channels",
              color = TextWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 12.dp)
            )

            ContactInfoItem(
              icon = Icons.Default.Forum,
              label = "WhatsApp Contact Desk",
              value = "Chat directly (+1 303-555-0199)",
              onClick = {
                // Direct WhatsApp URL hook
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=13035550199&text=Hello%20Sinan%20Creative%20team,%20I'd%20like%20to%20inquire%20about%20your%20services!"))
                try {
                  context.startActivity(intent)
                } catch (e: Exception) {
                  Toast.makeText(context, "Opening WhatsApp link...", Toast.LENGTH_SHORT).show()
                  uriHandler.openUri("https://api.whatsapp.com/send?phone=13035550199")
                }
              }
            )

            ContactInfoItem(
              icon = Icons.Default.Email,
              label = "Email Support Address",
              value = "sinancreatives8@gmail.com",
              onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                  data = Uri.parse("mailto:sinancreatives8@gmail.com")
                  putExtra(Intent.EXTRA_SUBJECT, "Inquiry for Sinan Creative Agency")
                }
                try {
                  context.startActivity(intent)
                } catch (e: Exception) {
                  uriHandler.openUri("mailto:sinancreatives8@gmail.com")
                }
              }
            )

            ContactInfoItem(
              icon = Icons.Default.LocationOn,
              label = "Business Studio Location",
              value = "Denver, Colorado, USA (Serving Teams Worldwide)",
              onClick = {
                uriHandler.openUri("https://maps.google.com/?q=Denver,Colorado")
              }
            )
          }

          // Dynamic form
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
              "Interactive Project Outline",
              color = TextWhite,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 16.dp)
            )

            // Input Fields
            OutlinedTextField(
              value = clientName,
              onValueChange = { clientName = it },
              label = { Text("Your Name", color = TextMuted) },
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = BrightViolet,
                unfocusedBorderColor = Color(0x33A855F7),
                focusedLabelColor = HotPinkAccent
              ),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("form_name_input"),
              singleLine = true
            )

            OutlinedTextField(
              value = clientPhone,
              onValueChange = { clientPhone = it },
              label = { Text("Phone Number", color = TextMuted) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = BrightViolet,
                unfocusedBorderColor = Color(0x33A855F7),
                focusedLabelColor = HotPinkAccent
              ),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("form_phone_input"),
              singleLine = true
            )

            OutlinedTextField(
              value = clientEmail,
              onValueChange = { clientEmail = it },
              label = { Text("Email Address", color = TextMuted) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = BrightViolet,
                unfocusedBorderColor = Color(0x33A855F7),
                focusedLabelColor = HotPinkAccent
              ),
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("form_email_input"),
              singleLine = true
            )

            // Service Required Picker Simulation
            Text(
              "Required Service:",
              color = TextWhite,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 6.dp)
            )

            val serviceOptions = remember {
              listOf(
                "Website Design & Development",
                "E-Commerce Solutions",
                "Logo & Brand Identity Design",
                "Social Media Management",
                "Digital Marketing",
                "SEO Optimization",
                "Photography & Videography",
                "AI-Powered Marketing Solutions"
              )
            }

            var expandedServicePicker by remember { mutableStateOf(false) }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .background(Color(0xFF0F0422), RoundedCornerShape(4.dp))
                .border(1.dp, Color(0x33A855F7), RoundedCornerShape(4.dp))
                .clickable { expandedServicePicker = !expandedServicePicker }
                .padding(14.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(text = selectedServiceRequired, color = TextWhite, fontSize = 14.sp)
                Icon(
                  imageVector = Icons.Default.KeyboardArrowDown,
                  contentDescription = "Select service",
                  tint = BrightViolet
                )
              }

              DropdownMenu(
                expanded = expandedServicePicker,
                onDismissRequest = { expandedServicePicker = false },
                modifier = Modifier
                  .background(DeepCardBg)
                  .border(1.dp, Color(0x55A855F7))
              ) {
                serviceOptions.forEach { option ->
                  DropdownMenuItem(
                    text = { Text(option, color = TextWhite) },
                    onClick = {
                      selectedServiceRequired = option
                      expandedServicePicker = false
                    }
                  )
                }
              }
            }

            OutlinedTextField(
              value = clientMessage,
              onValueChange = { clientMessage = it },
              label = { Text("Your Message", color = TextMuted) },
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite,
                focusedBorderColor = BrightViolet,
                unfocusedBorderColor = Color(0x33A855F7),
                focusedLabelColor = HotPinkAccent
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .padding(bottom = 16.dp)
                .testTag("form_message_input")
            )

            // Submit Button
            Button(
              onClick = {
                if (clientName.isBlank() || clientEmail.isBlank() || clientMessage.isBlank()) {
                  Toast.makeText(context, "Please complete Name, Email, and Message!", Toast.LENGTH_SHORT).show()
                } else {
                  // Simulate edge network transmission
                  coroutineScope.launch {
                    isSubmittingInquiry = true
                    delay(1200)
                    isSubmittingInquiry = false
                    lastSubmittedInquiryName = clientName
                    showSuccessDialog = true

                    // Reset form fields
                    clientName = ""
                    clientPhone = ""
                    clientEmail = ""
                    clientMessage = ""
                  }
                }
              },
              enabled = !isSubmittingInquiry,
              colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
              contentPadding = PaddingValues(),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSubmittingInquiry) Brush.linearGradient(listOf(Color.Gray, Color.Gray)) else primaryGradient)
                .testTag("submit_form_button")
            ) {
              if (isSubmittingInquiry) {
                CircularProgressIndicator(color = TextWhite, modifier = Modifier.size(20.dp))
              } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = TextWhite, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Submit Project Brief", color = TextWhite, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // --- FOOTER SECTION ---
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF070114))
          .padding(horizontal = 24.dp, vertical = 32.dp)
          .testTag("footer")
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .align(Alignment.Center)
        ) {
          // Glow Logo
          Text(
            text = "Sinan Creative.",
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = TextWhite,
            letterSpacing = 1.sp
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = "Your Vision, Our Creativity",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = HotPinkAccent,
            letterSpacing = 2.sp
          )

          Spacer(modifier = Modifier.height(20.dp))

          // Quick Links
          Text(
            text = "SERVICES • PORTFOLIO • STRATEGY • ABOUT US",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(24.dp))

          // Social icons mock row
          Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            listOf(
              Icons.Default.Public to "Web",
              Icons.Default.Send to "Telegram",
              Icons.Default.Email to "Mail",
              Icons.Default.Share to "Social"
            ).forEach { (icon, label) ->
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .background(Color(0xFF130132), CircleShape)
                  .border(0.5.dp, Color(0x33A855F7), CircleShape)
                  .clickable {
                    Toast.makeText(context, "Opening Sinan $label profile...", Toast.LENGTH_SHORT).show()
                  },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = icon,
                  contentDescription = label,
                  tint = TextWhite,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(28.dp))

          Divider(color = Color(0x11A855F7), thickness = 1.dp)

          Spacer(modifier = Modifier.height(16.dp))

          Text(
            text = "© 2026 Sinan Creative. All Rights Reserved.",
            color = TextMuted.copy(alpha = 0.5f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
          )

          // Extra spacing to prevent floating bottom nav overlap
          Spacer(modifier = Modifier.height(112.dp))
        }
      }
    }

    // --- FLOATING GLASSMORPHIC BOTTOM NAVIGATION BAR ---
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding() // AS PER FRONTEND DESIGN GUIDELINE SKILLS MANDATE
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .fillMaxWidth()
        .height(72.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0xEB130132)) // translucent rich purple matching bg-[#130132]/80 with backdrop blur
        .border(
          width = 1.dp,
          brush = Brush.linearGradient(
            colors = listOf(Color(0x26FFFFFF), Color(0x0DFFFFFF))
          ),
          shape = RoundedCornerShape(24.dp)
        )
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.Center
    ) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        val tabItems = remember {
          listOf(
            Triple(Icons.Default.Home, "Home", "Home"),
            Triple(Icons.Default.Info, "About", "About"),
            Triple(Icons.Default.Widgets, "Services", "Services"),
            Triple(Icons.Default.Send, "Contact", "Contact")
          )
        }

        tabItems.forEach { (icon, label, tabId) ->
          val isSelected = activeTab == tabId
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                coroutineScope.launch {
                  when (tabId) {
                    "Home" -> scrollState.animateScrollTo(0)
                    "About" -> scrollState.animateScrollTo((scrollState.maxValue * 0.20f).toInt())
                    "Services" -> scrollState.animateScrollTo((scrollState.maxValue * 0.50f).toInt())
                    "Contact" -> scrollState.animateScrollTo(scrollState.maxValue)
                  }
                }
              }
              .padding(vertical = 4.dp)
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .background(
                  color = if (isSelected) Color(0x336C3BFF) else Color.Transparent,
                  shape = RoundedCornerShape(12.dp)
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) BrightViolet else TextMuted.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = label,
              color = if (isSelected) TextWhite else TextMuted.copy(alpha = 0.5f),
              fontSize = 9.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
          }
        }
      }
    }

    // --- STICKY TRANSPARENT HEADER BAR ---
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(64.dp)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0xEE130132),
              Color(0xCC130132),
              Color(0x00000000)
            )
          )
        )
        .drawBehind {
          // Draw bottom glowing hairline divider if list is scrolled
          if (scrollState.value > 10) {
            drawLine(
              color = Color(0x44A855F7),
              start = Offset(0f, size.height),
              end = Offset(size.width, size.height),
              strokeWidth = 1.dp.toPx()
            )
          }
        }
        .padding(horizontal = 16.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Logo
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .background(RoyalPurple, RoundedCornerShape(8.dp))
              .drawBehind {
                drawCircle(
                  color = RoyalPurple.copy(alpha = 0.4f),
                  radius = size.width * 0.75f,
                  center = center
                )
              }
              .border(0.5.dp, TextWhite.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
          ) {
            Text(
              "SC",
              color = TextWhite,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          Column {
            Text(
              text = "Sinan Creative",
              color = TextWhite,
              fontSize = 14.sp,
              fontWeight = FontWeight.Black
            )
            Text(
              text = "Creative Agency",
              color = HotPinkAccent,
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp,
              modifier = Modifier.offset(y = (-2).dp)
            )
          }
        }

        // Menu Button
        Box(
          modifier = Modifier
            .size(36.dp)
            .background(Color(0x0DFFFFFF), CircleShape)
            .border(1.dp, Color(0x1AFFFFFF), CircleShape)
            .clickable {
              coroutineScope.launch {
                scrollState.animateScrollTo(scrollState.maxValue)
              }
            },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "WhatsApp Chat Support",
            tint = TextWhite,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    // --- SUCCESS DIALOG ---
    if (showSuccessDialog) {
      Dialog(
        onDismissRequest = { showSuccessDialog = false },
        properties = DialogProperties(usePlatformDefaultWidth = true)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeepCardBg)
            .border(1.dp, HotPinkAccent, RoundedCornerShape(16.dp))
            .padding(24.dp)
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier = Modifier
                .size(54.dp)
                .background(Color(0x3310B981), CircleShape)
                .border(2.dp, Color(0xFF10B981), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF10B981),
                modifier = Modifier.size(28.dp)
              )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
              text = "Brief Submitted Successfully!",
              color = TextWhite,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = "Thank you, $lastSubmittedInquiryName! We have securely queued your inquiry for '$selectedServiceRequired'. A principal strategist from Sinan Creative will email you or reach out on WhatsApp within 2 hours.",
              color = TextMuted,
              fontSize = 13.sp,
              lineHeight = 18.sp,
              textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
              onClick = { showSuccessDialog = false },
              colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text("Close Confirmation", color = TextWhite, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // --- PORTFOLIO DETAILS MODAL ---
    activeDetailsProject?.let { project ->
      Dialog(
        onDismissRequest = { activeDetailsProject = null },
        properties = DialogProperties(usePlatformDefaultWidth = true)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeepCardBg)
            .border(2.dp, project.accentColor, RoundedCornerShape(16.dp))
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .background(project.accentColor.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                  .border(0.5.dp, project.accentColor, RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 4.dp)
              ) {
                Text(
                  text = project.category.uppercase(),
                  color = project.accentColor,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Black
                )
              }

              IconButton(
                onClick = { activeDetailsProject = null },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close description",
                  tint = TextWhite,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = project.title,
              color = TextWhite,
              fontSize = 22.sp,
              fontWeight = FontWeight.Black
            )

            Text(
              text = "Client Partner: ${project.client}",
              color = HotPinkAccent,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Stat Block
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F0422), RoundedCornerShape(8.dp))
                .border(1.dp, project.accentColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(14.dp)
            ) {
              Column {
                Text(
                  "Verified Metric Success Output",
                  color = TextMuted,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  project.outcome,
                  color = Color.White,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Black,
                  modifier = Modifier.padding(top = 2.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              "Brief Outline",
              color = TextWhite,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 6.dp)
            )

            Text(
              text = project.description,
              color = TextMuted,
              fontSize = 13.sp,
              lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              "Technology / Deliverables System",
              color = TextWhite,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 8.dp)
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              project.tags.forEach { tag ->
                Box(
                  modifier = Modifier
                    .background(Color(0xFF0F0422), RoundedCornerShape(6.dp))
                    .border(0.5.dp, Color(0x33A855F7), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                  Text(text = tag, color = TextWhite, fontSize = 11.sp)
                }
              }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
              onClick = { activeDetailsProject = null },
              colors = ButtonDefaults.buttonColors(containerColor = project.accentColor),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text("Close Case Study", color = TextWhite, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    // --- SERVICE DETAILS MODAL ---
    activeDetailsService?.let { service ->
      Dialog(
        onDismissRequest = { activeDetailsService = null },
        properties = DialogProperties(usePlatformDefaultWidth = true)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DeepCardBg)
            .border(2.dp, BrightViolet, RoundedCornerShape(16.dp))
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .background(Color(0x33A855F7), CircleShape)
                  .border(1.dp, BrightViolet, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = service.icon,
                  contentDescription = null,
                  tint = TextWhite,
                  modifier = Modifier.size(18.dp)
                )
              }

              IconButton(
                onClick = { activeDetailsService = null },
                modifier = Modifier.size(32.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close",
                  tint = TextWhite,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = service.title,
              color = TextWhite,
              fontSize = 20.sp,
              fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
              text = service.description,
              color = TextMuted,
              fontSize = 13.sp,
              lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              "Methodology Deliverables:",
              color = TextWhite,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(bottom = 8.dp)
            )

            service.features.forEach { feat ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = HotPinkAccent,
                  modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = feat,
                  color = TextWhite,
                  fontSize = 13.sp
                )
              }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
              onClick = {
                activeDetailsService = null
                // Trigger scroll to form
                coroutineScope.launch {
                  scrollState.animateScrollTo(scrollState.maxValue)
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = BrightViolet),
              modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
              shape = RoundedCornerShape(8.dp)
            ) {
              Text("Inquire About This Service", color = TextWhite, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

// Reusable Components inside the package
@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(
      containerColor = Color(0x331B0B3C) // translucent deep violet
    ),
    border = BorderStroke(1.dp, Brush.linearGradient(
      colors = listOf(Color(0x33FFFFFF), Color(0x11FFFFFF))
    )),
    shape = RoundedCornerShape(16.dp)
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      content = content
    )
  }
}

@Composable
fun SectionTitle(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 18.dp)
  ) {
    Text(
      text = subtitle,
      color = HotPinkAccent,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 2.sp
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = title,
      color = TextWhite,
      fontSize = 24.sp,
      fontWeight = FontWeight.Black
    )
    Spacer(modifier = Modifier.height(8.dp))
    Box(
      modifier = Modifier
        .width(44.dp)
        .height(3.dp)
        .background(
          Brush.linearGradient(
            listOf(RoyalPurple, BrightViolet)
          ),
          RoundedCornerShape(1.5.dp)
        )
    )
  }
}

@Composable
fun ContactInfoItem(
  icon: ImageVector,
  label: String,
  value: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .background(Color(0x22FFFFFF), CircleShape)
        .border(0.5.dp, Color(0x44FFFFFF), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = TextWhite,
        modifier = Modifier.size(16.dp)
      )
    }

    Spacer(modifier = Modifier.width(14.dp))

    Column {
      Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      Text(text = value, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
  }
}

// Custom simple Modifiers to prevent layout expansion errors on wide screens
fun Modifier.maxSizeWidthIn(max: androidx.compose.ui.unit.Dp): Modifier = this.widthIn(max = max)
