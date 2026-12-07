export type UgandanSecondarySchool = { name: string; district: string; unebCentreNumber?: string }

export const ugandanSecondarySchools: UgandanSecondarySchool[] = [
  { name: 'Nyakwae Secondary School', district: 'Abim' },
  { name: 'Comboni Comprehensive College', district: 'Adjumani' },
  { name: 'Arinyapi Secondary School', district: 'Adjumani' },
  { name: 'Adjumani Model Secondary School', district: 'Adjumani' },
  { name: 'Pakele Comprehensive College', district: 'Adjumani' },
  { name: 'Lewa Senior Secondary', district: 'Adjumani' },
  { name: 'Pagiriya Secondary School', district: 'Adjumani' },
  { name: 'St. James Secondary School', district: 'Adjumani' },
  { name: 'Bezza Al-Hijji Senior Secondary School', district: 'Adjumani' },
  { name: 'Nile Spring Secondary School', district: 'Adjumani' },
  { name: 'Adropi Secondary School', district: 'Adjumani' },
  { name: 'Agojo We Secondary School', district: 'Adjumani' },
  { name: "Mary Assumpta Girls' S.S - Aliwanga", district: 'Adjumani' },
  { name: 'Combon Progressive College Adjumani', district: 'Adjumani' },
  { name: 'Safe Haven Christian High School', district: 'Agago' },
  { name: 'Wol Secondary School', district: 'Agago' },
  { name: 'Ajalia Secondary School', district: 'Agago' },
  { name: 'St. Francis High School', district: 'Agago' },
  { name: 'Patongo Home Base S.S', district: 'Agago' },
  { name: 'Mother Brenda Integrated Secondary School', district: 'Alebtong' },
  { name: 'The Olive Branch High School Alebtong', district: 'Alebtong' },
  { name: 'Alebtong Comprehensive Secondary School', district: 'Alebtong' },
  { name: 'Ajuri S.S', district: 'Alebtong' },
]

export function findUgandanSecondarySchool(name: string) {
  const normalizedName = name.trim().toLocaleLowerCase()
  return ugandanSecondarySchools.find((school) => school.name.toLocaleLowerCase() === normalizedName)
}

export const ugandanSchoolDirectorySource =
  'https://www.education.go.ug/wp-content/uploads/2026/06/private-Schools-as-of-may-2026.for-upload_compressed-1.pdf'
