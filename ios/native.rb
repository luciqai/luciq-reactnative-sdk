$luciq= { :version => '19.15.0' }
# This version isn't on CocoaPods trunk: an app links it by calling `use_luciq!` in its
# Podfile, which takes the release's own podspec. Remove once trunk has the pinned version.
$luciq[:podspec] = "https://raw.githubusercontent.com/luciqai/luciq-ios-sdk/#{$luciq[:version]}/Luciq.podspec"

# SwiftPM source for the native Luciq SDK (product `Luciq`).
$luciq_spm = {
  :url     => 'https://github.com/luciqai/luciq-ios-sdk',
  :product => 'Luciq',
}

# Opt in to SwiftPM with `LUCIQ_USE_SPM=1` (also needs `USE_FRAMEWORKS=dynamic`).
def luciq_spm_enabled?
  ENV['LUCIQ_USE_SPM'] == '1'
end

# Registers the SwiftPM dependency via React Native's `spm_dependency` global
# helper (defined in react_native_pods.rb, which the Podfile requires; available
# on React Native >= 0.75). It is a top-level method, so it lands on `main` and
# takes the spec as its first positional arg. Returns false when unavailable (no
# spec, or older React Native) so the caller falls back to CocoaPods.
def add_luciq_spm_dependency!(spec)
  return false unless spec
  return false unless respond_to?(:spm_dependency, true)

  spm_dependency(
    spec,
    :url => $luciq_spm[:url],
    :requirement => { :kind => 'exactVersion', :version => $luciq[:version] },
    :products => [$luciq_spm[:product]]
  )
  true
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
  end

  # From an app's Podfile with SwiftPM on: the library's podspec registers the package.
  return $luciq if spm_requested && !spec && respond_to?(:spm_dependency, true)

  # CocoaPods by default; SwiftPM only when opted in and supported.
  if spm_requested && add_luciq_spm_dependency!(spec)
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
