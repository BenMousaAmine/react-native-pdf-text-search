require 'json'

package = JSON.parse(File.read(File.join(__dir__, 'package.json')))

Pod::Spec.new do |s|
  s.name         = 'react-native-pdf-text-search'
  s.version      = package['version']
  s.summary      = package['description']
  s.license      = package['license']
  s.authors      = { 'Amine Ben Moussa' => 'amine.benmoussa1994@gmail.com' }
  s.homepage     = 'https://github.com/BenMousaAmine/react-native-pdf-text-search'
  s.platforms    = { :ios => '13.0' }
  s.source       = { :git => 'https://github.com/BenMousaAmine/react-native-pdf-text-search.git', :tag => "v#{s.version}" }

  s.source_files = 'ios/*.{h,m,mm,swift}'
  s.exclude_files = 'ios/Tests/**/*'

  s.dependency 'React-Core'
end
