import { unebSchoolCentres } from './uneb-school-centres'

export type UgandanSecondarySchool = { name: string; district: string; unebCentreNumber?: string; sourceYear?: number }

const ministrySchoolSuggestions: Record<string, UgandanSecondarySchool> = {
  'Nyakwae Secondary School': { name: 'Nyakwae Secondary School', district: 'Abim' },
  'Comboni Comprehensive College': { name: 'Comboni Comprehensive College', district: 'Adjumani' },
  'Arinyapi Secondary School': { name: 'Arinyapi Secondary School', district: 'Adjumani' },
  'Adjumani Model Secondary School': { name: 'Adjumani Model Secondary School', district: 'Adjumani' },
  'Pakele Comprehensive College': { name: 'Pakele Comprehensive College', district: 'Adjumani' },
  'Lewa Senior Secondary': { name: 'Lewa Senior Secondary', district: 'Adjumani' },
  'Pagiriya Secondary School': { name: 'Pagiriya Secondary School', district: 'Adjumani' },
  'St. James Secondary School': { name: 'St. James Secondary School', district: 'Adjumani' },
  'Bezza Al-Hijji Senior Secondary School': { name: 'Bezza Al-Hijji Senior Secondary School', district: 'Adjumani' },
  'Nile Spring Secondary School': { name: 'Nile Spring Secondary School', district: 'Adjumani' },
  'Adropi Secondary School': { name: 'Adropi Secondary School', district: 'Adjumani' },
  'Agojo We Secondary School': { name: 'Agojo We Secondary School', district: 'Adjumani' },
  "Mary Assumpta Girls' S.S - Aliwanga": { name: "Mary Assumpta Girls' S.S - Aliwanga", district: 'Adjumani' },
  'Combon Progressive College Adjumani': { name: 'Combon Progressive College Adjumani', district: 'Adjumani' },
  'Safe Haven Christian High School': { name: 'Safe Haven Christian High School', district: 'Agago' },
  'Wol Secondary School': { name: 'Wol Secondary School', district: 'Agago' },
  'Ajalia Secondary School': { name: 'Ajalia Secondary School', district: 'Agago' },
  'St. Francis High School': { name: 'St. Francis High School', district: 'Agago' },
  'Patongo Home Base S.S': { name: 'Patongo Home Base S.S', district: 'Agago' },
  'Mother Brenda Integrated Secondary School': { name: 'Mother Brenda Integrated Secondary School', district: 'Alebtong' },
  'The Olive Branch High School Alebtong': { name: 'The Olive Branch High School Alebtong', district: 'Alebtong' },
  'Alebtong Comprehensive Secondary School': { name: 'Alebtong Comprehensive Secondary School', district: 'Alebtong' },
  'Ajuri S.S': { name: 'Ajuri S.S', district: 'Alebtong' },
}

const normalizedSchoolName = (name: string) => name.trim().toLocaleLowerCase()

export const ugandanSecondarySchools: Record<string, UgandanSecondarySchool> = {
  ...Object.fromEntries(Object.entries(unebSchoolCentres).map(([name, school]) => [name, { name, ...school }])),
  ...Object.fromEntries(Object.entries(ministrySchoolSuggestions).filter(([name]) =>
    !Object.keys(unebSchoolCentres).some((centreName) => normalizedSchoolName(centreName) === normalizedSchoolName(name)))),
}

export const ugandanSecondarySchoolOptions = Object.values(ugandanSecondarySchools)
  .sort((left, right) => left.name.localeCompare(right.name))

export function findUgandanSecondarySchool(name: string) {
  const schoolName = Object.keys(ugandanSecondarySchools)
    .find((candidate) => normalizedSchoolName(candidate) === normalizedSchoolName(name))
  return schoolName ? ugandanSecondarySchools[schoolName] : undefined
}

export const unebCentreDirectorySource = 'https://hecarethforyou.blogspot.com/2014/08/uneb-centre-numbers-for-o-and-level.html'
export const ugandanSchoolDirectorySource =
  'https://www.education.go.ug/wp-content/uploads/2026/06/private-Schools-as-of-may-2026.for-upload_compressed-1.pdf'
