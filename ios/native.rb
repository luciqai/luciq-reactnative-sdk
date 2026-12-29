$luciq= { :version => '19.15.0' }
# This version isn't on CocoaPods trunk: an app links it by calling `use_luciq!` in its
# Podfile, which takes the release's own podspec. Remove once trunk has the pinned version.
$luciq[:podspec] = "https://raw.githubusercontent.com/luciqai/luciq-ios-sdk/#{$luciq[:version]}/Luciq.podspec"

# SwiftPM source for the native Luciq SDK. The product `Luciq` delivers `LuciqSDK.framework`.
$luciq_spm = {
  :url       => 'https://github.com/luciqai/luciq-ios-sdk',
  :product   => 'Luciq',
  :framework => 'LuciqSDK',
}

# Opt in to SwiftPM with `LUCIQ_USE_SPM=1` (also needs `USE_FRAMEWORKS=dynamic`).
def luciq_spm_enabled?
  ENV['LUCIQ_USE_SPM'] == '1'
end

# Whether React Native's `spm_dependency` helper can embed the package's framework in the
# app (React Native >= 0.89). Older versions link the framework without embedding it, so
# the app crashes at launch with `Library not loaded: @rpath/LuciqSDK.framework/LuciqSDK`.
def luciq_spm_supported?
  respond_to?(:spm_dependency, true) &&
    method(:spm_dependency).parameters.include?([:key, :embed_frameworks])
end

# Registers the SwiftPM dependency via React Native's `spm_dependency` global helper
# (defined in react_native_pods.rb, which the Podfile requires). `embed_frameworks` is
# required: it defaults to the product name, and a name that matches no framework is
# skipped without an error.
def add_luciq_spm_dependency!(spec)
  spm_dependency(
    spec,
    :url => $luciq_spm[:url],
    :requirement => { :kind => 'exactVersion', :version => $luciq[:version] },
    :products => [$luciq_spm[:product]],
    :embed_frameworks => [$luciq_spm[:framework]]
  )
end

def use_luciq! (spec = nil)
  version = $luciq[:version]

  # SwiftPM bridging requires dynamic frameworks for the whole target. If SPM is
  # requested without them, warn and fall back to CocoaPods rather than aborting
  # the install (a lingering LUCIQ_USE_SPM env var must never break pod install).
  spm_requested = luciq_spm_enabled?
  if spm_requested && ENV['USE_FRAMEWORKS'] != 'dynamic'
    Pod::UI.warn '[Luciq] LUCIQ_USE_SPM=1 requires USE_FRAMEWORKS=dynamic; ' \
                 'falling back to CocoaPods.'
    spm_requested = false
  elsif spm_requested && !luciq_spm_supported?
    Pod::UI.warn '[Luciq] LUCIQ_USE_SPM=1 requires React Native 0.89 or later; ' \
                 'falling back to CocoaPods. If the Luciq pod cannot be found, add the ' \
                 'Podfile lines from the installation steps in the @luciq/react-native README.'
    spm_requested = false
  end

  # From an app's Podfile with SwiftPM on: the library's podspec registers the package.
  return $luciq if spm_requested && !spec

  # CocoaPods by default; SwiftPM only when opted in and supported.
  if spm_requested
    add_luciq_spm_dependency!(spec)
    Pod::UI.puts "[Luciq] Linking native SDK #{version} via SwiftPM".green
  else
    Pod::UI.puts "[Luciq] Linking native SDK #{version} via CocoaPods".green
    if (!spec)
      $luciq[:podspec] ? pod('Luciq', :podspec => $luciq[:podspec]) : pod('Luciq', version)
    else
      spec.dependency 'Luciq', version
    end
  end

  $luciq
end
